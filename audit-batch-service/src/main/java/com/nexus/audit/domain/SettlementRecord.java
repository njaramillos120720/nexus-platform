package com.nexus.audit.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "settlement_records")
public class SettlementRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false)
    private String bankTransactionId;

    @Column(nullable = false)
    private String orderReference;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal settledAmount;

    @Column(nullable = false)
    private String reconciliationStatus;

    @Column(nullable = false)
    private Instant processedAt;

    protected SettlementRecord() {}

    public SettlementRecord(String bankTransactionId, String orderReference,
                            BigDecimal settledAmount, String reconciliationStatus) {
        this.bankTransactionId = bankTransactionId;
        this.orderReference = orderReference;
        this.settledAmount = settledAmount;
        this.reconciliationStatus = reconciliationStatus;
        this.processedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public String getBankTransactionId() { return bankTransactionId; }
    public String getOrderReference() { return orderReference; }
    public BigDecimal getSettledAmount() { return settledAmount; }
    public String getReconciliationStatus() { return reconciliationStatus; }
    public Instant getProcessedAt() { return processedAt; }
}
