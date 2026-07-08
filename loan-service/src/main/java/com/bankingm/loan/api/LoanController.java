package com.bankingm.loan.api;

import com.bankingm.loan.api.LoanDtos.*;
import com.bankingm.loan.domain.Loan;
import com.bankingm.loan.domain.LoanPayment;
import com.bankingm.loan.repository.LoanPaymentRepository;
import com.bankingm.loan.repository.LoanRepository;
import com.bankingm.loan.service.LoanApplicationService;
import com.bankingm.loan.service.LoanPaymentService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
public class LoanController {

    private final LoanApplicationService loanApplicationService;
    private final LoanPaymentService loanPaymentService;
    private final LoanRepository loanRepository;
    private final LoanPaymentRepository loanPaymentRepository;

    public LoanController(LoanApplicationService loanApplicationService, LoanPaymentService loanPaymentService,
                           LoanRepository loanRepository, LoanPaymentRepository loanPaymentRepository) {
        this.loanApplicationService = loanApplicationService;
        this.loanPaymentService = loanPaymentService;
        this.loanRepository = loanRepository;
        this.loanPaymentRepository = loanPaymentRepository;
    }

    @PostMapping("/apply")
    public LoanView apply(@Valid @RequestBody LoanApplicationRequest request) {
        return loanApplicationService.apply(request);
    }

    @GetMapping("/account/{accountNumber}")
    public List<LoanView> forAccount(@PathVariable String accountNumber) {
        return loanRepository.findByAccountNumber(accountNumber).stream().map(this::toView).toList();
    }

    @GetMapping("/{id}/schedule")
    public List<LoanPaymentView> schedule(@PathVariable Long id) {
        return loanPaymentRepository.findByLoanIdOrderByInstallmentNumberAsc(id).stream()
                .map(this::toPaymentView)
                .toList();
    }

    @PostMapping("/{id}/payments/{installmentNumber}/pay")
    public void payInstallment(@PathVariable Long id, @PathVariable int installmentNumber) {
        loanPaymentService.payInstallment(id, installmentNumber);
    }

    private LoanView toView(Loan loan) {
        return new LoanView(loan.getId(), loan.getAccountNumber(), loan.getLoanType(), loan.getPrincipalMinor(),
                loan.getAnnualRateBps(), loan.getTermMonths(), loan.getStatus(), loan.getCreditScore(),
                loan.getRiskReason(), loan.getEmiMinor());
    }

    private LoanPaymentView toPaymentView(LoanPayment p) {
        return new LoanPaymentView(p.getInstallmentNumber(), p.getDueDate(), p.getPrincipalMinor(),
                p.getInterestMinor(), p.getTotalMinor(), p.getStatus().name());
    }
}
