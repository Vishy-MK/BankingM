package com.bankingm.ledger.outbox;

import com.bankingm.ledger.domain.OutboxEvent;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Separated from {@link OutboxRelay} so the {@code @CircuitBreaker}/{@code
 * @Retry} annotations are applied via Spring AOP proxy - calling this
 * through the injected bean (rather than a self-invoked method in the same
 * class) is required for the proxy to intercept the call.
 */
@Component
public class KafkaEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;

    public KafkaEventPublisher(KafkaTemplate<String, String> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    @CircuitBreaker(name = "kafkaPublisher", fallbackMethod = "publishFailed")
    @Retry(name = "kafkaPublisher")
    public void publish(OutboxEvent event) {
        try {
            kafkaTemplate.send(event.getEventType(), event.getPayload()).get(5, TimeUnit.SECONDS);
        } catch (Exception e) {
            throw new OutboxPublishException("Kafka send failed for outbox event " + event.getId(), e);
        }
    }

    @SuppressWarnings("unused")
    private void publishFailed(OutboxEvent event, Throwable t) {
        log.error("Circuit open or retries exhausted publishing outbox event id={}", event.getId(), t);
        throw new OutboxPublishException("Unable to publish outbox event " + event.getId(), t);
    }
}
