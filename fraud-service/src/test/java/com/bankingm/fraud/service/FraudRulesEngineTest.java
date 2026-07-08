package com.bankingm.fraud.service;

import com.bankingm.common.events.TransactionCreatedEvent;
import com.bankingm.fraud.AbstractIntegrationTest;
import com.bankingm.fraud.domain.ObservedTransaction;
import com.bankingm.fraud.repository.ObservedTransactionRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class FraudRulesEngineTest extends AbstractIntegrationTest {

    @Autowired
    private FraudRulesEngine rulesEngine;
    @Autowired
    private ObservedTransactionRepository observedTransactionRepository;

    @Test
    void smallDaytimeTransactionIsNotFlagged() {
        var event = new TransactionCreatedEvent(1L, "ACC-1", "ACC-2", 1_000, "USD",
                daytime());

        var verdict = rulesEngine.evaluate(event);

        assertThat(verdict.flagged()).isFalse();
    }

    @Test
    void highAmountAloneIsFlagged() {
        var event = new TransactionCreatedEvent(2L, "ACC-1", "ACC-2", 600_000, "USD",
                daytime());

        var verdict = rulesEngine.evaluate(event);

        assertThat(verdict.flagged()).isTrue();
        assertThat(verdict.reason()).contains("exceeds high-value threshold");
    }

    @Test
    void rapidTransactionsFromSameAccountTripVelocityRule() {
        String account = "ACC-VELOCITY";
        Instant now = daytime();

        // Rule reads prior observations from the DB (populated by
        // FraudCheckService in production); seed them directly here since
        // this test targets FraudRulesEngine.evaluate() in isolation.
        observedTransactionRepository.save(new ObservedTransaction(10L, account, 1_000, now));
        observedTransactionRepository.save(new ObservedTransaction(11L, account, 1_000, now.plusSeconds(10)));
        observedTransactionRepository.save(new ObservedTransaction(12L, account, 1_000, now.plusSeconds(20)));

        // A 4th transaction within the window should now trip velocity (limit is 3).
        var verdict = rulesEngine.evaluate(
                new TransactionCreatedEvent(13L, account, "ACC-X", 1_000, "USD", now.plusSeconds(25)));

        assertThat(verdict.flagged()).isTrue();
        assertThat(verdict.reason()).contains("transactions from");
    }

    @Test
    void nightActivityAddsRiskButDoesNotAloneFlag() {
        Instant night = Instant.parse("2026-01-01T03:00:00Z");
        var event = new TransactionCreatedEvent(20L, "ACC-1", "ACC-2", 1_000, "USD", night);

        var verdict = rulesEngine.evaluate(event);

        assertThat(verdict.flagged()).isFalse();
        assertThat(verdict.reason()).contains("night-hours activity");
    }

    private Instant daytime() {
        return Instant.now().atZone(ZoneOffset.UTC).withHour(14).toInstant();
    }
}
