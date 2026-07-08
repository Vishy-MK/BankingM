package com.bankingm.ledger.api;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public record TransferRequest(
        @NotBlank String idempotencyKey,
        @NotBlank String fromAccountNumber,
        @NotBlank String toAccountNumber,
        @Positive long amountMinor,
        @NotBlank String currency,
        // Optional: when set, this transfer is to a registered beneficiary
        // and must pass verification/cooling-off/daily-limit checks (see
        // TransferExecutor). Null means a direct internal transfer between
        // the caller's own accounts.
        Long beneficiaryId
) {
}
