package com.bankingm.audit.repository;

import com.bankingm.audit.domain.AuditLogEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLogEntry, Long> {
    List<AuditLogEntry> findByAggregateIdOrderByIdAsc(String aggregateId);

    List<AuditLogEntry> findAllByOrderByIdAsc();

    /**
     * Test-only: the entity exposes no payload setter because production
     * code must never mutate an appended record. This bulk update exists
     * solely so tests can simulate an out-of-band tamper (e.g. an operator
     * editing the row directly in the DB) and assert {@code
     * verifyChainIntegrity()} catches it.
     */
    @Modifying
    @Query("update AuditLogEntry e set e.payload = :payload where e.id = :id")
    void testOnlyOverwritePayload(Long id, String payload);
}
