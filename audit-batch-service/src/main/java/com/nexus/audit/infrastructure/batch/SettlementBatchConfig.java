package com.nexus.audit.infrastructure.batch;

import com.nexus.audit.domain.SettlementRecord;
import com.nexus.audit.domain.SettlementRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.Step;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.infrastructure.item.ItemProcessor;
import org.springframework.batch.infrastructure.item.data.RepositoryItemWriter;
import org.springframework.batch.infrastructure.item.data.builder.RepositoryItemWriterBuilder;
import org.springframework.batch.infrastructure.item.file.FlatFileItemReader;
import org.springframework.batch.infrastructure.item.file.builder.FlatFileItemReaderBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.transaction.PlatformTransactionManager;

import java.math.BigDecimal;

@Configuration
public class SettlementBatchConfig {

    private static final Logger log = LoggerFactory.getLogger(SettlementBatchConfig.class);

    public record CsvSettlementRow(String bankTxId, String orderRef, BigDecimal amount) {
    }

    @Bean
    public FlatFileItemReader<CsvSettlementRow> settlementCsvReader() {
        return new FlatFileItemReaderBuilder<CsvSettlementRow>()
                .name("settlementCsvReader")
                .resource(new ClassPathResource("daily_settlement.csv"))
                .linesToSkip(1)
                .delimited()
                .names("bankTxId", "orderRef", "amount")
                .targetType(CsvSettlementRow.class)
                .build();
    }

    @Bean
    public ItemProcessor<CsvSettlementRow, SettlementRecord> settlementProcessor() {
        return row -> {
            String status = row.amount().compareTo(BigDecimal.ZERO) > 0
                    ? "RECONCILED"
                    : "DISCREPANCY_NEGATIVE_AMOUNT";
            log.info("[Spring Batch] Procesando fila {} -> Estado: {}", row.bankTxId(), status);
            return new SettlementRecord(row.bankTxId(), row.orderRef(), row.amount(), status);
        };
    }

    @Bean
    public RepositoryItemWriter<SettlementRecord> settlementWriter(SettlementRepository repository) {
        return new RepositoryItemWriterBuilder<SettlementRecord>()
                .repository(repository)
                .methodName("save")
                .build();
    }

    @Bean
    public Step reconcileStep(JobRepository jobRepository,
                              PlatformTransactionManager transactionManager,
                              FlatFileItemReader<CsvSettlementRow> reader,
                              ItemProcessor<CsvSettlementRow, SettlementRecord> processor,
                              RepositoryItemWriter<SettlementRecord> writer) {
        return new StepBuilder("reconcileStep", jobRepository)
                .<CsvSettlementRow, SettlementRecord>chunk(3, transactionManager)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();

    }

    @Bean
    public Job dailySettlementJob(JobRepository jobRepository, Step reconcileStep) {
        return new JobBuilder("dailySettlementJob", jobRepository)
                .start(reconcileStep)
                .build();
    }
}
