package com.bankingm.ledger.outbox;

import com.bankingm.ledger.domain.OutboxEvent;
import com.bankingm.ledger.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Relays the transactional outbox to Kafka. Because {@link
 * com.bankingm.ledger.service.TransferExecutor} writes the outbox row in the
 * same DB transaction as the ledger mutation, this poller only has to solve
 * "deliver a row that's definitely committed" - never "keep Postgres and
 * Kafka in sync across two separate commits". If Kafka is unreachable, the
 * {@link KafkaEventPublisher} circuit breaker trips, that row is skipped for
 * this tick, and it stays unpublished to be retried on the next tick
 * (at-least-once delivery; consumers must be idempotent).
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxEventRepository outboxEventRepository;
    private final KafkaEventPublisher kafkaEventPublisher;

    public OutboxRelay(OutboxEventRepository outboxEventRepository, KafkaEventPublisher kafkaEventPublisher) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaEventPublisher = kafkaEventPublisher;
    }

    @Scheduled(fixedDelayString = "${bankingm.outbox.poll-interval-ms:500}")
    @Transactional
    public void relayPendingEvents() {
        List<OutboxEvent> pending = outboxEventRepository.findTop100ByPublishedAtIsNullOrderByCreatedAtAsc();
        for (OutboxEvent event : pending) {
            try {
                kafkaEventPublisher.publish(event);
                event.markPublished();
            } catch (Exception e) {
                log.warn("Failed to publish outbox event id={} eventType={}, will retry next tick",
                        event.getId(), event.getEventType(), e);
            }
        }
    }
}
