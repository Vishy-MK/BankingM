package com.bankingm.ledger.api;

import com.bankingm.ledger.domain.AccountFrozenException;
import com.bankingm.ledger.domain.BeneficiaryCoolingOffException;
import com.bankingm.ledger.domain.BeneficiaryDailyLimitExceededException;
import com.bankingm.ledger.domain.BeneficiaryNotEligibleException;
import com.bankingm.ledger.domain.BeneficiaryVerificationException;
import com.bankingm.ledger.domain.InsufficientFundsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(InsufficientFundsException.class)
    public ResponseEntity<Map<String, String>> handleInsufficientFunds(InsufficientFundsException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(Map.of("error", "INSUFFICIENT_FUNDS", "message", e.getMessage()));
    }

    @ExceptionHandler({BeneficiaryCoolingOffException.class, BeneficiaryNotEligibleException.class,
            BeneficiaryDailyLimitExceededException.class})
    public ResponseEntity<Map<String, String>> handleBeneficiaryRuleViolation(RuntimeException e) {
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY)
                .body(Map.of("error", "BENEFICIARY_RULE_VIOLATION", "message", e.getMessage()));
    }

    @ExceptionHandler(BeneficiaryVerificationException.class)
    public ResponseEntity<Map<String, String>> handleBeneficiaryVerification(BeneficiaryVerificationException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "BENEFICIARY_VERIFICATION_FAILED", "message", e.getMessage()));
    }

    @ExceptionHandler(AccountFrozenException.class)
    public ResponseEntity<Map<String, String>> handleAccountFrozen(AccountFrozenException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "ACCOUNT_FROZEN", "message", e.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException e) {
        return ResponseEntity.badRequest()
                .body(Map.of("error", "BAD_REQUEST", "message", e.getMessage()));
    }

    @ExceptionHandler(IllegalStateException.class)
    public ResponseEntity<Map<String, String>> handleConflict(IllegalStateException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(Map.of("error", "INVALID_STATE", "message", e.getMessage()));
    }
}
