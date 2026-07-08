package com.bankingm.audit.service;

import com.bankingm.audit.AbstractIntegrationTest;
import com.bankingm.audit.domain.AuditLogEntry;
import com.bankingm.audit.repository.AuditLogRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

class AuditLogServiceTest extends AbstractIntegrationTest {

    @Autowired
    private AuditLogService auditLogService;
    @Autowired
    private AuditLogRepository auditLogRepository;

    @Test
    void chainVerifiesIntactAfterHonestAppends() {
        auditLogService.append("transaction-created", "1", "{\"amount\":100}");
        auditLogService.append("transaction-created", "2", "{\"amount\":200}");
        auditLogService.append("fraud-check", "2", "{\"flagged\":false}");

        assertThat(auditLogService.verifyChainIntegrity()).isEmpty();
    }

    @Test
    @Transactional
    void tamperingWithAHistoricalRecordIsDetected() {
        auditLogService.append("transaction-created", "10", "{\"amount\":100}");
        AuditLogEntry entry = auditLogService.append("transaction-created", "11", "{\"amount\":200}");
        auditLogService.append("transaction-created", "12", "{\"amount\":300}");

        // Simulate an operator directly editing a historical row in the DB -
        // exactly the scenario the hash chain exists to catch.
        auditLogRepository.testOnlyOverwritePayload(entry.getId(), "{\"amount\":999999}");
        auditLogRepository.flush();

        assertThat(auditLogService.verifyChainIntegrity())
                .hasValueSatisfying(tamperedId -> assertThat(tamperedId).isEqualTo(entry.getId()));
    }
}
