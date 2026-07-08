package com.bankingm.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;

/**
 * Append-only double-entry record. For every transaction, the sum of DEBIT
 * entries must equal the sum of CREDIT entries — this table is the audit
 * source of truth; {@link Account#getBalanceMinor()} is a cached projection.
 */
@Entity
@Table(name = "journal_entries")
public class JournalEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "transaction_id", nullable = false)
    private Long transactionId;

    @Column(name = "account_id", nullable = false)
    private Long accountId;

    @Enumerated(EnumType.STRING)
    @Column(name = "entry_type", nullable = false)
    private EntryType entryType;

    @Column(name = "amount_minor", nullable = false)
    private long amountMinor;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected JournalEntry() {
    }

    public JournalEntry(Long transactionId, Long accountId, EntryType entryType, long amountMinor) {
        this.transactionId = transactionId;
        this.accountId = accountId;
        this.entryType = entryType;
        this.amountMinor = amountMinor;
    }

    public Long getId() {
        return id;
    }

    public Long getTransactionId() {
        return transactionId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public EntryType getEntryType() {
        return entryType;
    }

    public long getAmountMinor() {
        return amountMinor;
    }
}
