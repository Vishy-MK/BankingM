package com.bankingm.notification.service;

import com.bankingm.notification.AbstractIntegrationTest;
import com.bankingm.notification.domain.Channel;
import com.bankingm.notification.domain.NotificationType;
import com.bankingm.notification.repository.NotificationRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class NotificationServiceTest extends AbstractIntegrationTest {

    @Autowired
    private NotificationService notificationService;
    @Autowired
    private NotificationRepository notificationRepository;

    @Test
    void redeliveredKafkaMessageDoesNotDoubleSend() {
        // Simulates Kafka at-least-once redelivery of the same fraud-check
        // event (e.g. consumer crashes after processing but before offset
        // commit): the same (transactionId, type, channel) is sent twice.
        for (int i = 0; i < 2; i++) {
            notificationService.send("ACC-1", Channel.EMAIL, NotificationType.FRAUD_ALERT,
                    999L, "Unusual activity", "flagged: high amount");
        }

        assertThat(notificationRepository.findByAccountNumberOrderByCreatedAtDesc("ACC-1")).hasSize(1);
    }
}
