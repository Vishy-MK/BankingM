package com.bankingm.notification.service;

import com.bankingm.notification.domain.Channel;
import com.bankingm.notification.domain.Notification;
import com.bankingm.notification.domain.NotificationType;
import com.bankingm.notification.repository.NotificationRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * No real email/SMS provider is wired up (out of scope for a portfolio
 * project) - "sending" means logging a clearly-labeled simulated delivery
 * and persisting the notification for history/audit. The unique constraint
 * on (transactionId, type, channel) is what actually matters here: Kafka's
 * at-least-once delivery means this listener can be invoked more than once
 * for the same event, and a real provider integration must not double-send.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository notificationRepository;

    public NotificationService(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional
    public void send(String accountNumber, Channel channel, NotificationType type,
                      Long transactionId, String subject, String body) {
        try {
            notificationRepository.save(
                    new Notification(accountNumber, channel, type, transactionId, subject, body));
        } catch (DataIntegrityViolationException e) {
            log.debug("Notification for transaction={} type={} channel={} already sent, skipping duplicate",
                    transactionId, type, channel);
            return;
        }
        log.info("[SIMULATED {}] To account {}: {} - {}", channel, accountNumber, subject, body);
    }
}
