package com.bankingm.loan.service;

import com.bankingm.loan.domain.LoanPayment;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class LoanCalculatorTest {

    private final LoanCalculator calculator = new LoanCalculator();

    @Test
    void emiMatchesKnownReducingBalanceExample() {
        // 100,000.00 (10,000,000 minor units) at 12% APR over 12 months.
        // Standard reducing-balance EMI for these inputs is ~8,884.88.
        long emi = calculator.calculateEmiMinor(10_000_000L, 1200, 12);

        assertThat(emi).isBetween(888_000L, 889_000L);
    }

    @Test
    void zeroInterestLoanSplitsPrincipalEvenly() {
        long emi = calculator.calculateEmiMinor(1_200_000L, 0, 12);
        assertThat(emi).isEqualTo(100_000L);
    }

    @Test
    void scheduleFullyAmortizesPrincipalWithNoDrift() {
        long principal = 10_000_000L;
        int rateBps = 1200;
        int termMonths = 12;
        long emi = calculator.calculateEmiMinor(principal, rateBps, termMonths);

        List<LoanPayment> schedule = calculator.generateSchedule(
                1L, principal, rateBps, termMonths, emi, LocalDate.now());

        long totalPrincipalPaid = schedule.stream().mapToLong(LoanPayment::getPrincipalMinor).sum();
        assertThat(totalPrincipalPaid).isEqualTo(principal);
        assertThat(schedule).hasSize(termMonths);
        assertThat(schedule.get(0).getInstallmentNumber()).isEqualTo(1);
        assertThat(schedule.get(termMonths - 1).getInstallmentNumber()).isEqualTo(termMonths);
    }

    @Test
    void interestPortionDecreasesOverTimeAsBalanceAmortizes() {
        long principal = 10_000_000L;
        int rateBps = 1200;
        int termMonths = 12;
        long emi = calculator.calculateEmiMinor(principal, rateBps, termMonths);

        List<LoanPayment> schedule = calculator.generateSchedule(
                1L, principal, rateBps, termMonths, emi, LocalDate.now());

        assertThat(schedule.get(0).getInterestMinor()).isGreaterThan(schedule.get(termMonths - 1).getInterestMinor());
    }
}
