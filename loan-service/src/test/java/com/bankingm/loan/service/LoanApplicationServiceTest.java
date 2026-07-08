package com.bankingm.loan.service;

import com.bankingm.loan.AbstractIntegrationTest;
import com.bankingm.loan.api.LoanDtos.LoanApplicationRequest;
import com.bankingm.loan.api.LoanDtos.LoanView;
import com.bankingm.loan.domain.LoanStatus;
import com.bankingm.loan.domain.LoanType;
import com.bankingm.loan.repository.LoanPaymentRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

class LoanApplicationServiceTest extends AbstractIntegrationTest {

    @Autowired
    private LoanApplicationService loanApplicationService;
    @Autowired
    private LoanPaymentRepository loanPaymentRepository;

    @Test
    void wellQualifiedApplicantIsApprovedWithARepaymentSchedule() {
        var request = new LoanApplicationRequest(
                "ACC-1", LoanType.PERSONAL, 200_000L, 12, 500_000L, 50_000L, 0, 0);

        LoanView view = loanApplicationService.apply(request);

        assertThat(view.status()).isEqualTo(LoanStatus.ACTIVE);
        assertThat(view.emiMinor()).isNotNull().isPositive();

        var schedule = loanPaymentRepository.findByLoanIdOrderByInstallmentNumberAsc(view.id());
        assertThat(schedule).hasSize(12);
        long totalPrincipal = schedule.stream().mapToLong(p -> p.getPrincipalMinor()).sum();
        assertThat(totalPrincipal).isEqualTo(200_000L);
    }

    @Test
    void poorCreditProfileIsRejectedWithAnExplainableReason() {
        var request = new LoanApplicationRequest(
                "ACC-2", LoanType.PERSONAL, 200_000L, 12, 100_000L, 90_000L, 3, 5);

        LoanView view = loanApplicationService.apply(request);

        assertThat(view.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(view.riskReason()).isNotBlank();
        assertThat(view.emiMinor()).isNull();
        assertThat(loanPaymentRepository.findByLoanIdOrderByInstallmentNumberAsc(view.id())).isEmpty();
    }

    @Test
    void requestingMoreThanEligibleAmountIsRejectedEvenWithGoodScore() {
        var request = new LoanApplicationRequest(
                "ACC-3", LoanType.PERSONAL, 50_000_000L, 12, 500_000L, 50_000L, 0, 0);

        LoanView view = loanApplicationService.apply(request);

        assertThat(view.status()).isEqualTo(LoanStatus.REJECTED);
        assertThat(view.riskReason()).contains("exceeds eligible amount");
    }
}
