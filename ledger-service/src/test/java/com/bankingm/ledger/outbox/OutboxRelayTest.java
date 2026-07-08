package com.bankingm.ledger.outbox;

import com.bankingm.common.kafka.KafkaTopics;
import com.bankingm.ledger.AbstractIntegrationTest;
import com.bankingm.ledger.api.TransferRequest;
import com.bankingm.ledger.domain.Account;
import com.bankingm.ledger.repository.AccountRepository;
import com.bankingm.ledger.service.TransferService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.consumer.ConsumerRecords;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves the outbox pattern end-to-end: a transfer committed via the API
 * results in a message actually landing on the {@code transaction-created}
 * Kafka topic, published by the relay's background poller rather than the
 * request thread.
 */
class OutboxRelayTest extends AbstractIntegrationTest {

    @Autowired
    private TransferService transferService;
    @Autowired
    private AccountRepository accountRepository;

    @Test
    void committedTransferIsRelayedToKafka() {
        Account from = accountRepository.save(new Account("ACC-FROM", "USD", 100_000L));
        Account to = accountRepository.save(new Account("ACC-TO", "USD", 0L));

        var request = new TransferRequest(
                "outbox-" + UUID.randomUUID(), from.getAccountNumber(), to.getAccountNumber(), 2_500, "USD", null);
        var response = transferService.transfer(request);

        Map<String, Object> consumerProps = KafkaTestUtils.consumerProps(
                KAFKA.getBootstrapServers(), "test-group-" + UUID.randomUUID(), "true");
        consumerProps.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
        consumerProps.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
        consumerProps.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);

        try (Consumer<String, String> consumer = new DefaultKafkaConsumerFactory<String, String>(consumerProps)
                .createConsumer()) {
            consumer.subscribe(List.of(KafkaTopics.TRANSACTION_CREATED));

            ConsumerRecords<String, String> records = poll(consumer);
            assertThat(records.count()).isGreaterThanOrEqualTo(1);

            boolean found = false;
            for (ConsumerRecord<String, String> record : records) {
                if (record.value().contains("\"transactionId\":" + response.transactionId())) {
                    found = true;
                }
            }
            assertThat(found).as("expected transaction-created event for transaction %s", response.transactionId())
                    .isTrue();
        }
    }

    private ConsumerRecords<String, String> poll(Consumer<String, String> consumer) {
        // The relay ticks every 500ms (see application.yml); poll a few
        // times to give it a chance to run before failing.
        for (int i = 0; i < 10; i++) {
            ConsumerRecords<String, String> records = consumer.poll(Duration.ofSeconds(2));
            if (!records.isEmpty()) {
                return records;
            }
        }
        return ConsumerRecords.empty();
    }
}
