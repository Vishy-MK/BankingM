package com.bankingm.loan.service;

import com.bankingm.loan.domain.LoanPayment;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Standard reducing-balance EMI: {@code EMI = P * r * (1+r)^n / ((1+r)^n - 1)},
 * where {@code r} is the monthly rate. All arithmetic is done in
 * {@link BigDecimal} (never double) to avoid compounding rounding error over
 * a multi-year amortization schedule; final minor-unit amounts are rounded
 * with {@link RoundingMode#HALF_EVEN} (banker's rounding, the same
 * convention used throughout the ledger). Because rounding each installment
 * independently would drift the last payment off by a few cents from "loan
 * fully repaid", the final installment absorbs whatever principal remainder
 * is left over instead of following the formula exactly.
 */
@Component
public class LoanCalculator {

    private static final MathContext MC = new MathContext(20);

    public long calculateEmiMinor(long principalMinor, int annualRateBps, int termMonths) {
        BigDecimal principal = BigDecimal.valueOf(principalMinor);
        BigDecimal monthlyRate = monthlyRate(annualRateBps);

        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(termMonths), 0, RoundingMode.HALF_EVEN).longValueExact();
        }

        BigDecimal onePlusR = BigDecimal.ONE.add(monthlyRate);
        BigDecimal onePlusRPowN = onePlusR.pow(termMonths, MC);
        BigDecimal numerator = principal.multiply(monthlyRate, MC).multiply(onePlusRPowN, MC);
        BigDecimal denominator = onePlusRPowN.subtract(BigDecimal.ONE, MC);

        return numerator.divide(denominator, 0, RoundingMode.HALF_EVEN).longValueExact();
    }

    public List<LoanPayment> generateSchedule(Long loanId, long principalMinor, int annualRateBps,
                                               int termMonths, long emiMinor, LocalDate firstDueDate) {
        BigDecimal monthlyRate = monthlyRate(annualRateBps);
        BigDecimal outstanding = BigDecimal.valueOf(principalMinor);
        List<LoanPayment> schedule = new ArrayList<>(termMonths);

        for (int installment = 1; installment <= termMonths; installment++) {
            BigDecimal interest = outstanding.multiply(monthlyRate, MC)
                    .setScale(0, RoundingMode.HALF_EVEN);
            long interestMinor = interest.longValueExact();

            long principalPortionMinor;
            if (installment == termMonths) {
                // Last installment: pay off whatever principal remains exactly,
                // rather than compounding rounding error from every prior month.
                principalPortionMinor = outstanding.setScale(0, RoundingMode.HALF_EVEN).longValueExact();
            } else {
                principalPortionMinor = emiMinor - interestMinor;
            }

            schedule.add(new LoanPayment(loanId, installment, firstDueDate.plusMonths(installment - 1),
                    principalPortionMinor, interestMinor));

            outstanding = outstanding.subtract(BigDecimal.valueOf(principalPortionMinor));
        }

        return schedule;
    }

    private BigDecimal monthlyRate(int annualRateBps) {
        // bps -> decimal fraction -> monthly: (bps / 10_000) / 12
        return BigDecimal.valueOf(annualRateBps)
                .divide(BigDecimal.valueOf(10_000), MC)
                .divide(BigDecimal.valueOf(12), MC);
    }
}
