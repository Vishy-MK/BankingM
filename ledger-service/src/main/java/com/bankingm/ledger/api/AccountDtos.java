package com.bankingm.ledger.api;

import com.bankingm.ledger.domain.AccountStatus;
import com.bankingm.ledger.domain.AccountType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;

public final class AccountDtos {

    private AccountDtos() {
    }

    public record OpenAccountRequest(
            @Email @NotBlank String ownerEmail,
            @NotNull AccountType accountType,
            @NotBlank String currency,
            @PositiveOrZero long initialDepositMinor) {
    }

    public record AccountView(
            Long id,
            String accountNumber,
            String routingNumber,
            AccountType accountType,
            String currency,
            long availableBalanceMinor,
            long currentBalanceMinor,
            int interestRateBps,
            AccountStatus status,
            long dailyLimitMinor) {
    }
}
