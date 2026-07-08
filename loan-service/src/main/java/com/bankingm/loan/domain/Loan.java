package com.bankingm.loan.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "loans")
public class Loan {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "loan_type", nullable = false)
    private LoanType loanType;

    @Column(name = "principal_minor", nullable = false)
    private long principalMinor;

    // Annual interest rate in basis points (1 bps = 0.01%), e.g. 1050 = 10.50%.
    // Avoids floating-point percentages anywhere in persisted state.
    @Column(name = "annual_rate_bps", nullable = false)
    private int annualRateBps;

    @Column(name = "term_months", nullable = false)
    private int termMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;

    @Column(name = "credit_score", nullable = false)
    private int creditScore;

    @Column(name = "risk_reason")
    private String riskReason;

    @Column(name = "emi_minor")
    private Long emiMinor;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "decided_at")
    private Instant decidedAt = Instant.now();

    protected Loan() {
    }

    public Loan(String accountNumber, LoanType loanType, long principalMinor, int annualRateBps,
                int termMonths, LoanStatus status, int creditScore, String riskReason, Long emiMinor) {
        this.accountNumber = accountNumber;
        this.loanType = loanType;
        this.principalMinor = principalMinor;
        this.annualRateBps = annualRateBps;
        this.termMonths = termMonths;
        this.status = status;
        this.creditScore = creditScore;
        this.riskReason = riskReason;
        this.emiMinor = emiMinor;
    }

    public Long getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public LoanType getLoanType() {
        return loanType;
    }

    public long getPrincipalMinor() {
        return principalMinor;
    }

    public int getAnnualRateBps() {
        return annualRateBps;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public int getCreditScore() {
        return creditScore;
    }

    public String getRiskReason() {
        return riskReason;
    }

    public Long getEmiMinor() {
        return emiMinor;
    }
}
