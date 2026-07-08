package com.bankingm.fraud.service;

import com.bankingm.common.events.FraudCheckEvent;
import com.bankingm.common.events.TransactionCreatedEvent;
import com.bankingm.common.kafka.KafkaTopics;
import com.bankingm.fraud.domain.FraudAlert;
import com.bankingm.fraud.domain.ObservedTransaction;
import com.bankingm.fraud.repository.FraudAlertRepository;
import com.bankingm.fraud.repository.ObservedTransactionRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FraudCheckService {

    private static final Logger log = LoggerFactory.getLogger(FraudCheckService.class);

    private final ObservedTransactionRepository observedTransactionRepository;
    private final FraudAlertRepository fraudAlertRepository;
    private final FraudRulesEngine rulesEngine;
    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;

    public FraudCheckService(ObservedTransactionRepository observedTransactionRepository,
                              FraudAlertRepository fraudAlertRepository,
                              FraudRulesEngine rulesEngine,
                              KafkaTemplate<String, String> kafkaTemplate,
                              ObjectMapper objectMapper) {
        this.observedTransactionRepository = observedTransactionRepository;
        this.fraudAlertRepository = fraudAlertRepository;
        this.rulesEngine = rulesEngine;
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public void evaluate(TransactionCreatedEvent event) {
        // Recorded before evaluation so a burst of transactions from the
        // same account counts itself toward the velocity rule.
        observedTransactionRepository.save(new ObservedTransaction(
                event.transactionId(), event.fromAccountNumber(), event.amountMinor(), event.occurredAt()));

        FraudRulesEngine.Verdict verdict = rulesEngine.evaluate(event);

        fraudAlertRepository.save(new FraudAlert(
                event.transactionId(), event.fromAccountNumber(), verdict.flagged(),
                verdict.riskScore(), verdict.reason()));

        if (verdict.flagged()) {
            log.warn("Transaction {} flagged: score={} reason={}",
                    event.transactionId(), verdict.riskScore(), verdict.reason());
        }

        publishVerdict(event, verdict);
    }

    private void publishVerdict(TransactionCreatedEvent event, FraudRulesEngine.Verdict verdict) {
        try {
            var fraudEvent = new FraudCheckEvent(event.transactionId(), event.fromAccountNumber(),
                    verdict.flagged(), verdict.reason(), verdict.riskScore(), event.occurredAt());
            kafkaTemplate.send(KafkaTopics.FRAUD_CHECK, objectMapper.writeValueAsString(fraudEvent));
        } catch (Exception e) {
            log.error("Failed to publish fraud-check event for transaction {}", event.transactionId(), e);
        }
    }
}
