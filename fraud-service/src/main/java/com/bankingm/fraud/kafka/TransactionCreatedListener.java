package com.bankingm.fraud.kafka;

import com.bankingm.common.events.TransactionCreatedEvent;
import com.bankingm.common.kafka.KafkaTopics;
import com.bankingm.fraud.service.FraudCheckService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class TransactionCreatedListener {

    private static final Logger log = LoggerFactory.getLogger(TransactionCreatedListener.class);

    private final FraudCheckService fraudCheckService;
    private final ObjectMapper objectMapper;

    public TransactionCreatedListener(FraudCheckService fraudCheckService, ObjectMapper objectMapper) {
        this.fraudCheckService = fraudCheckService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = KafkaTopics.TRANSACTION_CREATED, groupId = "fraud-service")
    public void onTransactionCreated(String payload) {
        try {
            TransactionCreatedEvent event = objectMapper.readValue(payload, TransactionCreatedEvent.class);
            fraudCheckService.evaluate(event);
        } catch (Exception e) {
            log.error("Failed to process transaction-created payload: {}", payload, e);
        }
    }
}
