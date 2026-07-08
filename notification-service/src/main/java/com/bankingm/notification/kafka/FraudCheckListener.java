package com.bankingm.notification.kafka;

import com.bankingm.common.events.FraudCheckEvent;
import com.bankingm.common.kafka.KafkaTopics;
import com.bankingm.notification.domain.Channel;
import com.bankingm.notification.domain.NotificationType;
import com.bankingm.notification.service.NotificationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class FraudCheckListener {

    private static final Logger log = LoggerFactory.getLogger(FraudCheckListener.class);

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public FraudCheckListener(NotificationService notificationService, ObjectMapper objectMapper) {
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = KafkaTopics.FRAUD_CHECK, groupId = "notification-service")
    public void onFraudCheck(String payload) {
        try {
            FraudCheckEvent event = objectMapper.readValue(payload, FraudCheckEvent.class);
            if (!event.flagged()) {
                return;
            }
            notificationService.send(
                    event.accountNumber(), Channel.EMAIL, NotificationType.FRAUD_ALERT,
                    event.transactionId(),
                    "Unusual activity detected on your account",
                    "We flagged transaction #%d as potentially fraudulent: %s"
                            .formatted(event.transactionId(), event.reason()));
        } catch (Exception e) {
            log.error("Failed to process fraud-check payload: {}", payload, e);
        }
    }
}
