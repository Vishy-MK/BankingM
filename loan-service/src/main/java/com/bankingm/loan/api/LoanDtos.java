package com.bankingm.loan.api;

import com.bankingm.loan.domain.LoanStatus;
import com.bankingm.loan.domain.LoanType;
import jakarta.validation.constraints.*;

import java.time.LocalDate;

public final class LoanDtos {

    private LoanDtos() {
    }

    public record LoanApplicationRequest(
            @NotBlank String accountNumber,
            @NotNull LoanType loanType,
            @Positive long principalMinor,
            @Min(1) @Max(360) int termMonths,
            @PositiveOrZero long monthlyIncomeMinor,
            @PositiveOrZero long monthlyDebtMinor,
            @PositiveOrZero int existingLoansCount,
            @PositiveOrZero int latePaymentsCount) {
    }

    public record LoanView(
            Long id, String accountNumber, LoanType loanType, long principalMinor, int annualRateBps,
            int termMonths, LoanStatus status, int creditScore, String riskReason, Long emiMinor) {
    }

    public record LoanPaymentView(
            int installmentNumber, LocalDate dueDate, long principalMinor, long interestMinor,
            long totalMinor, String status) {
    }
}
