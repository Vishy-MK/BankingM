package com.bankingm.fraud.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "observed_transactions")
public class ObservedTransaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false)
    private Long transactionId;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ObservedTransaction() {
    }

    public ObservedTransaction(Long transactionId, String accountNumber, long amountMinor, Instant occurredAt) {
        this.transactionId = transactionId;
        this.accountNumber = accountNumber;
        this.amountMinor = amountMinor;
        this.occurredAt = occurredAt;
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public long getAmountMinor() {
        return amountMinor;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
