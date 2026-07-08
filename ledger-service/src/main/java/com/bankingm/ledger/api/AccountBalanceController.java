package com.bankingm.ledger.api;

import com.bankingm.ledger.service.AccountBalanceService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountBalanceController {

    private final AccountBalanceService accountBalanceService;

    public AccountBalanceController(AccountBalanceService accountBalanceService) {
        this.accountBalanceService = accountBalanceService;
    }

    @GetMapping("/{accountNumber}/balance")
    public AccountBalanceView getBalance(@PathVariable String accountNumber) {
        return accountBalanceService.getBalance(accountNumber);
    }
}
