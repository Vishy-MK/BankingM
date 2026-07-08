package com.bankingm.fraud.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "fraud_alerts")
public class FraudAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false)
    private Long transactionId;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Column(nullable = false)
    private boolean flagged;

    @Column(name = "risk_score", nullable = false)
    private int riskScore;

    private String reason;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected FraudAlert() {
    }

    public FraudAlert(Long transactionId, String accountNumber, boolean flagged, int riskScore, String reason) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.flagged = flagged;
        this.riskScore = riskScore;
        this.reason = reason;
    }

    public Long getId() {
        return id;
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public boolean isFlagged() {
        return flagged;
    }

    public int getRiskScore() {
        return riskScore;
    }

    public String getReason() {
        return reason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
