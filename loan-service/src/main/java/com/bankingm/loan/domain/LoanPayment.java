package com.bankingm.loan.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "loan_payments")
public class LoanPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "loan_id", nullable = false)
    private Long loanId;

    @Column(name = "installment_number", nullable = false)
    private int installmentNumber;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "principal_minor", nullable = false)
    private long principalMinor;

    @Column(name = "interest_minor", nullable = false)
    private long interestMinor;

    @Column(name = "total_minor", nullable = false)
    private long totalMinor;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PaymentStatus status = PaymentStatus.SCHEDULED;

    @Column(name = "paid_at")
    private Instant paidAt;

    protected LoanPayment() {
    }

    public LoanPayment(Long loanId, int installmentNumber, LocalDate dueDate,
                        long principalMinor, long interestMinor) {
        this.loanId = loanId;
        this.installmentNumber = installmentNumber;
        this.dueDate = dueDate;
        this.principalMinor = principalMinor;
        this.interestMinor = interestMinor;
        this.totalMinor = principalMinor + interestMinor;
    }

    public void markPaid(Instant now) {
        if (status == PaymentStatus.PAID) {
            throw new IllegalStateException("Installment already paid");
        }
        this.status = PaymentStatus.PAID;
        this.paidAt = now;
    }

    public Long getId() {
        return id;
    }

    public Long getLoanId() {
        return loanId;
    }

    public int getInstallmentNumber() {
        return installmentNumber;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public long getPrincipalMinor() {
        return principalMinor;
    }

    public long getInterestMinor() {
        return interestMinor;
    }

    public long getTotalMinor() {
        return totalMinor;
    }

    public PaymentStatus getStatus() {
        return status;
    }
}
