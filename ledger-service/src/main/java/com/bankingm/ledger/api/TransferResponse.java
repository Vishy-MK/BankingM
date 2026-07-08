package com.bankingm.ledger.api;

import com.bankingm.ledger.domain.TransactionStatus;

public record TransferResponse(
        Long transactionId,
        String idempotencyKey,
        TransactionStatus status,
        boolean replayed
) {
}
