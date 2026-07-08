package com.bankingm.loan.repository;

import com.bankingm.loan.domain.LoanPayment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LoanPaymentRepository extends JpaRepository<LoanPayment, Long> {
    List<LoanPayment> findByLoanIdOrderByInstallmentNumberAsc(Long loanId);

    Optional<LoanPayment> findByLoanIdAndInstallmentNumber(Long loanId, int installmentNumber);
}
