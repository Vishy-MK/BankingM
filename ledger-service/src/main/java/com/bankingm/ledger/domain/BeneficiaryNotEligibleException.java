package com.bankingm.ledger.domain;

public class BeneficiaryNotEligibleException extends RuntimeException {
    public BeneficiaryNotEligibleException(String message) {
        super(message);
    }
}
