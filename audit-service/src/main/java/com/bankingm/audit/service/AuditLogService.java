package com.bankingm.audit.service;

import com.bankingm.audit.domain.AuditChainHead;
import com.bankingm.audit.domain.AuditLogEntry;
import com.bankingm.audit.repository.AuditChainHeadRepository;
import com.bankingm.audit.repository.AuditLogRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;

/**
 * Tamper-evident append-only log: {@code recordHash = SHA256(prevHash +
 * eventType + aggregateId + payload)}. Because each row commits to the hash
 * of the row before it, modifying or deleting any historical row breaks the
 * chain from that point forward - {@link #verifyChainIntegrity()} detects
 * this by recomputing hashes from genesis and comparing against what's
 * stored.
 *
 * Appends are serialized via a {@code SELECT ... FOR UPDATE} on the
 * single-row {@code audit_chain_head} table, so two concurrent Kafka
 * consumer threads can never both read the same "current tail" and each
 * link their record to unrelated siblings instead of a genuine chain.
 */
@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final AuditChainHeadRepository chainHeadRepository;

    public AuditLogService(AuditLogRepository auditLogRepository, AuditChainHeadRepository chainHeadRepository) {
        this.auditLogRepository = auditLogRepository;
        this.chainHeadRepository = chainHeadRepository;
    }

    @Transactional
    public AuditLogEntry append(String eventType, String aggregateId, String payload) {
        AuditChainHead head = chainHeadRepository.lockHead();
        String prevHash = head.getLastHash();
        String recordHash = computeHash(prevHash, eventType, aggregateId, payload);

        AuditLogEntry entry = new AuditLogEntry(eventType, aggregateId, payload, prevHash, recordHash);
        auditLogRepository.save(entry);

        head.setLastHash(recordHash);
        return entry;
    }

    /** Recomputes the chain from genesis; returns the id of the first tampered record, or empty if intact. */
    public java.util.Optional<Long> verifyChainIntegrity() {
        List<AuditLogEntry> entries = auditLogRepository.findAllByOrderByIdAsc();
        String expectedPrevHash = "0".repeat(64);
        for (AuditLogEntry entry : entries) {
            if (!entry.getPrevHash().equals(expectedPrevHash)) {
                return java.util.Optional.of(entry.getId());
            }
            String expectedHash = computeHash(entry.getPrevHash(), entry.getEventType(),
                    entry.getAggregateId(), entry.getPayload());
            if (!expectedHash.equals(entry.getRecordHash())) {
                return java.util.Optional.of(entry.getId());
            }
            expectedPrevHash = entry.getRecordHash();
        }
        return java.util.Optional.empty();
    }

    private static String computeHash(String prevHash, String eventType, String aggregateId, String payload) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            String content = prevHash + "|" + eventType + "|" + aggregateId + "|" + payload;
            byte[] hash = digest.digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
