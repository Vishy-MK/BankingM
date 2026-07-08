package com.bankingm.audit.api;

import com.bankingm.audit.domain.AuditLogEntry;
import com.bankingm.audit.repository.AuditLogRepository;
import com.bankingm.audit.service.AuditLogService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/audit")
public class AuditController {

    private final AuditLogRepository auditLogRepository;
    private final AuditLogService auditLogService;

    public AuditController(AuditLogRepository auditLogRepository, AuditLogService auditLogService) {
        this.auditLogRepository = auditLogRepository;
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<AuditLogEntry> byAggregateId(@RequestParam String aggregateId) {
        return auditLogRepository.findByAggregateIdOrderByIdAsc(aggregateId);
    }

    @GetMapping("/verify")
    public Map<String, Object> verify() {
        var tamperedAt = auditLogService.verifyChainIntegrity();
        Map<String, Object> result = new java.util.HashMap<>();
        result.put("intact", tamperedAt.isEmpty());
        result.put("firstTamperedRecordId", tamperedAt.orElse(null));
        return result;
    }
}
