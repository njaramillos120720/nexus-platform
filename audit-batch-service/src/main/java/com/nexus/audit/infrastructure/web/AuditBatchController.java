package com.nexus.audit.infrastructure.web;

import com.nexus.audit.domain.AuditLogDocument;
import com.nexus.audit.domain.AuditLogRepository;
import com.nexus.audit.domain.SettlementRecord;
import com.nexus.audit.domain.SettlementRepository;
import org.springframework.batch.core.job.Job;
import org.springframework.batch.core.job.parameters.JobParameters;
import org.springframework.batch.core.job.parameters.JobParametersBuilder;
import org.springframework.batch.core.launch.JobOperator;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/audit")
public class AuditBatchController {

    private final AuditLogRepository auditLogRepository;
    private final SettlementRepository settlementRepository;
    private final JobOperator jobOperator;
    private final Job dailySettlementJob;

    public AuditBatchController(AuditLogRepository auditLogRepository,
                                SettlementRepository settlementRepository,
                                JobOperator jobOperator,
                                Job dailySettlementJob) {
        this.auditLogRepository = auditLogRepository;
        this.settlementRepository = settlementRepository;
        this.jobOperator = jobOperator;
        this.dailySettlementJob = dailySettlementJob;
    }

    @GetMapping("/events/{orderId}")
    public ResponseEntity<List<AuditLogDocument>> getAuditTrail(@PathVariable String orderId) {
        return ResponseEntity.ok(auditLogRepository.findByReferenceId(orderId));
    }

    @PostMapping("/batch/reconcile")
    public ResponseEntity<Map<String, String>> runReconciliationBatch() throws Exception {
        JobParameters params = new JobParametersBuilder()
                .addLong("runTimestamp", System.currentTimeMillis())
                .toJobParameters();
        var execution = jobOperator.start(dailySettlementJob, params);
        return ResponseEntity.ok(Map.of(
                "jobName", "dailySettlementJob",
                "status", execution.getStatus().name()
        ));
    }

    @GetMapping("/batch/settlements")
    public ResponseEntity<List<SettlementRecord>> getSettlements() {
        return ResponseEntity.ok(settlementRepository.findAll());
    }
}
