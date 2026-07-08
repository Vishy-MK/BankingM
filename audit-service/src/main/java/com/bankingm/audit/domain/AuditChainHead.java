package com.bankingm.audit.domain;

import jakarta.persistence.*;

/**
 * Single-row table. Locking this row (see AuditLogService) serializes
 * concurrent appends so "the current chain tail" is never read/written
 * racily by two consumers at once.
 */
@Entity
@Table(name = "audit_chain_head")
public class AuditChainHead {

    @Id
    private Short id;

    @Column(name = "last_hash", nullable = false, length = 64)
    private String lastHash;

    protected AuditChainHead() {
    }

    public String getLastHash() {
        return lastHash;
    }

    public void setLastHash(String lastHash) {
        this.lastHash = lastHash;
    }
}
