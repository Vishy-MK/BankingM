package com.bankingm.loan.service;

import com.bankingm.loan.api.LoanDtos.LoanApplicationRequest;
import com.bankingm.loan.api.LoanDtos.LoanView;
import com.bankingm.loan.domain.Loan;
import com.bankingm.loan.domain.LoanStatus;
import com.bankingm.loan.repository.LoanPaymentRepository;
import com.bankingm.loan.repository.LoanRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Map;

/**
 * Loan decisions are made synchronously and deterministically (no manual
 * underwriter queue in this system): credit score and affordability are
 * computed immediately, and the loan goes straight to ACTIVE or REJECTED.
 * A real bank would insert a human-review step for edge cases; this is a
 * documented simplification, not an oversight.
 */
@Service
public class LoanApplicationService {

    private static final Map<com.bankingm.loan.domain.LoanType, Integer> BASE_RATE_BPS_BY_TYPE = Map.of(
            com.bankingm.loan.domain.LoanType.HOME, 750,
            com.bankingm.loan.domain.LoanType.AUTO, 950,
            com.bankingm.loan.domain.LoanType.EDUCATION, 850,
            com.bankingm.loan.domain.LoanType.PERSONAL, 1400
    );

    private final LoanRepository loanRepository;
    private final LoanPaymentRepository loanPaymentRepository;
    private final CreditScoreEngine creditScoreEngine;
    private final LoanCalculator loanCalculator;
    private final int minApprovalScore;

    public LoanApplicationService(LoanRepository loanRepository,
                                   LoanPaymentRepository loanPaymentRepository,
                                   CreditScoreEngine creditScoreEngine,
                                   LoanCalculator loanCalculator,
                                   @Value("${bankingm.loan.min-approval-score:600}") int minApprovalScore) {
        this.loanRepository = loanRepository;
        this.loanPaymentRepository = loanPaymentRepository;
        this.creditScoreEngine = creditScoreEngine;
        this.loanCalculator = loanCalculator;
        this.minApprovalScore = minApprovalScore;
    }

    @Transactional
    public LoanView apply(LoanApplicationRequest request) {
        var profile = new CreditScoreEngine.CreditProfile(
                request.monthlyIncomeMinor(), request.monthlyDebtMinor(),
                request.existingLoansCount(), request.latePaymentsCount());
        var scoreResult = creditScoreEngine.calculate(profile);
        long eligiblePrincipal = creditScoreEngine.eligiblePrincipalMinor(profile, scoreResult.score());
        int rateBps = BASE_RATE_BPS_BY_TYPE.get(request.loanType());

        if (scoreResult.score() < minApprovalScore) {
            return persistRejected(request, scoreResult,
                    "Credit score %d is below the minimum approval threshold of %d. %s"
                            .formatted(scoreResult.score(), minApprovalScore, String.join("; ", scoreResult.factors())));
        }
        if (request.principalMinor() > eligiblePrincipal) {
            return persistRejected(request, scoreResult,
                    "Requested amount %d exceeds eligible amount %d for this income/score tier"
                            .formatted(request.principalMinor(), eligiblePrincipal));
        }

        long emiMinor = loanCalculator.calculateEmiMinor(request.principalMinor(), rateBps, request.termMonths());

        Loan loan = new Loan(request.accountNumber(), request.loanType(), request.principalMinor(), rateBps,
                request.termMonths(), LoanStatus.ACTIVE, scoreResult.score(),
                String.join("; ", scoreResult.factors()), emiMinor);
        loanRepository.save(loan);

        var schedule = loanCalculator.generateSchedule(loan.getId(), request.principalMinor(), rateBps,
                request.termMonths(), emiMinor, LocalDate.now().plusMonths(1));
        loanPaymentRepository.saveAll(schedule);

        return toView(loan);
    }

    private LoanView persistRejected(LoanApplicationRequest request, CreditScoreEngine.ScoreResult scoreResult,
                                      String reason) {
        int rateBps = BASE_RATE_BPS_BY_TYPE.get(request.loanType());
        Loan loan = new Loan(request.accountNumber(), request.loanType(), request.principalMinor(), rateBps,
                request.termMonths(), LoanStatus.REJECTED, scoreResult.score(), reason, null);
        loanRepository.save(loan);
        return toView(loan);
    }

    private LoanView toView(Loan loan) {
        return new LoanView(loan.getId(), loan.getAccountNumber(), loan.getLoanType(), loan.getPrincipalMinor(),
                loan.getAnnualRateBps(), loan.getTermMonths(), loan.getStatus(), loan.getCreditScore(),
                loan.getRiskReason(), loan.getEmiMinor());
    }
}
