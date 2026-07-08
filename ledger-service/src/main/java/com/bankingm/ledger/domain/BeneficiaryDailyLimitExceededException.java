package com.bankingm.ledger.domain;

public class BeneficiaryDailyLimitExceededException extends RuntimeException {
    public BeneficiaryDailyLimitExceededException(String message) {
        super(message);
    }
}
