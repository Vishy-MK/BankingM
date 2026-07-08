package com.bankingm.ledger.domain;

public class InsufficientFundsException extends RuntimeException {
    public InsufficientFundsException(String accountNumber, long requestedMinor, long availableMinor) {
        super("Account %s has insufficient funds: requested=%d available=%d"
                .formatted(accountNumber, requestedMinor, availableMinor));
    }
}
