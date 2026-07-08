package com.bankingm.common.events;

import java.time.Instant;

/**
 * Shape published to {@code transaction-created} by the ledger's outbox
 * relay and consumed by fraud-service and audit-service. Keeping this as a
 * shared record (rather than each consumer parsing raw JSON independently)
 * means producer and consumers can't silently drift on field names.
 */
public record TransactionCreatedEvent(
        Long transactionId,
        String fromAccountNumber,
        String toAccountNumber,
        long amountMinor,
        String currency,
        Instant occurredAt
) {
}
