package com.bankingm.common.events;

import java.time.Instant;

/**
 * Published to {@code fraud-check} by fraud-service after evaluating a
 * transaction, consumed by notification-service to alert the customer when
 * {@code flagged} is true.
 */
public record FraudCheckEvent(
        Long transactionId,
        String accountNumber,
        boolean flagged,
        String reason,
        int riskScore,
        Instant occurredAt
) {
}
