package com.bankingm.audit.kafka;

import com.bankingm.common.kafka.KafkaTopics;
import com.bankingm.audit.service.AuditLogService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AuditEventListener {

    private static final Logger log = LoggerFactory.getLogger(AuditEventListener.class);

    private final AuditLogService auditLogService;
    private final ObjectMapper objectMapper;

    public AuditEventListener(AuditLogService auditLogService, ObjectMapper objectMapper) {
        this.auditLogService = auditLogService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = KafkaTopics.TRANSACTION_CREATED, groupId = "audit-service")
    public void onTransactionCreated(String payload) {
        String aggregateId = extractAggregateId(payload, "transactionId");
        auditLogService.append(KafkaTopics.TRANSACTION_CREATED, aggregateId, payload);
        log.debug("Recorded audit entry for transaction {}", aggregateId);
    }

    @KafkaListener(topics = KafkaTopics.FRAUD_CHECK, groupId = "audit-service")
    public void onFraudCheck(String payload) {
        String aggregateId = extractAggregateId(payload, "transactionId");
        auditLogService.append(KafkaTopics.FRAUD_CHECK, aggregateId, payload);
    }

    private String extractAggregateId(String payload, String field) {
        try {
            JsonNode node = objectMapper.readTree(payload).get(field);
            return node != null ? node.asText() : "unknown";
        } catch (Exception e) {
            log.warn("Could not parse aggregate id from payload, using 'unknown'", e);
            return "unknown";
        }
    }
}
