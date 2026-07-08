package com.bankingm.fraud.service;

import com.bankingm.common.events.TransactionCreatedEvent;
import com.bankingm.fraud.domain.ObservedTransaction;
import com.bankingm.fraud.repository.ObservedTransactionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic, rules-based risk scoring - deliberately not a black-box ML
 * model. A bank's fraud decisions need to be explainable to a customer,
 * an auditor, and a regulator; "the model said so" doesn't satisfy any of
 * those audiences, but "3 transfers in 2 minutes plus a large amount"
 * does. Each rule contributes an independent score and a human-readable
 * reason; {@link #evaluate} sums them and flags above a threshold.
 */
@Component
public class FraudRulesEngine {

    private final ObservedTransactionRepository observedTransactionRepository;
    private final long highAmountThresholdMinor;
    private final int velocityWindowSeconds;
    private final int velocityMaxCount;
    private final int flagThreshold;

    public FraudRulesEngine(ObservedTransactionRepository observedTransactionRepository,
                             @Value("${bankingm.fraud.high-amount-threshold-minor:500000}") long highAmountThresholdMinor,
                             @Value("${bankingm.fraud.velocity-window-seconds:120}") int velocityWindowSeconds,
                             @Value("${bankingm.fraud.velocity-max-count:3}") int velocityMaxCount,
                             @Value("${bankingm.fraud.flag-threshold:50}") int flagThreshold) {
        this.observedTransactionRepository = observedTransactionRepository;
        this.highAmountThresholdMinor = highAmountThresholdMinor;
        this.velocityWindowSeconds = velocityWindowSeconds;
        this.velocityMaxCount = velocityMaxCount;
        this.flagThreshold = flagThreshold;
    }

    public record Verdict(boolean flagged, int riskScore, String reason) {
    }

    public Verdict evaluate(TransactionCreatedEvent event) {
        List<String> reasons = new ArrayList<>();
        int score = 0;

        score += highAmountRule(event, reasons);
        score += velocityRule(event, reasons);
        score += nightActivityRule(event, reasons);

        boolean flagged = score >= flagThreshold;
        String reason = reasons.isEmpty() ? "No risk factors triggered" : String.join("; ", reasons);
        return new Verdict(flagged, score, reason);
    }

    private int highAmountRule(TransactionCreatedEvent event, List<String> reasons) {
        if (event.amountMinor() >= highAmountThresholdMinor) {
            reasons.add("Amount %d exceeds high-value threshold %d".formatted(event.amountMinor(), highAmountThresholdMinor));
            return 40;
        }
        return 0;
    }

    private int velocityRule(TransactionCreatedEvent event, List<String> reasons) {
        Instant since = event.occurredAt().minusSeconds(velocityWindowSeconds);
        List<ObservedTransaction> recent = observedTransactionRepository
                .findByAccountNumberAndOccurredAtAfter(event.fromAccountNumber(), since);
        if (recent.size() >= velocityMaxCount) {
            reasons.add("%d transactions from %s in the last %ds (limit %d)"
                    .formatted(recent.size(), event.fromAccountNumber(), velocityWindowSeconds, velocityMaxCount));
            return 40;
        }
        return 0;
    }

    private int nightActivityRule(TransactionCreatedEvent event, List<String> reasons) {
        int hour = event.occurredAt().atZone(ZoneOffset.UTC).getHour();
        if (hour < 5) {
            reasons.add("Transaction occurred at %02d:00 UTC (night-hours activity)".formatted(hour));
            return 20;
        }
        return 0;
    }
}
