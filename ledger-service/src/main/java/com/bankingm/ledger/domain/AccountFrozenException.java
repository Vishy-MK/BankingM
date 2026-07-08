package com.bankingm.ledger.domain;

public class AccountFrozenException extends RuntimeException {
    public AccountFrozenException(String accountNumber, AccountStatus status) {
        super("Account %s is %s and cannot be debited".formatted(accountNumber, status));
    }
}
