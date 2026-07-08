package com.bankingm.loan.service;

import com.bankingm.loan.domain.LoanPayment;
import com.bankingm.loan.repository.LoanPaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class LoanPaymentService {

    private final LoanPaymentRepository loanPaymentRepository;

    public LoanPaymentService(LoanPaymentRepository loanPaymentRepository) {
        this.loanPaymentRepository = loanPaymentRepository;
    }

    @Transactional
    public void payInstallment(Long loanId, int installmentNumber) {
        LoanPayment payment = loanPaymentRepository.findByLoanIdAndInstallmentNumber(loanId, installmentNumber)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No installment %d for loan %d".formatted(installmentNumber, loanId)));
        payment.markPaid(Instant.now());
    }
}
