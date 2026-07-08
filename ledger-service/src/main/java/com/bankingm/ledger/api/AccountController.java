package com.bankingm.ledger.api;

import com.bankingm.ledger.api.AccountDtos.AccountView;
import com.bankingm.ledger.api.AccountDtos.OpenAccountRequest;
import com.bankingm.ledger.service.AccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

    private final AccountService accountService;

    public AccountController(AccountService accountService) {
        this.accountService = accountService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AccountView open(@Valid @RequestBody OpenAccountRequest request) {
        return accountService.open(request);
    }

    @GetMapping("/owner/{ownerEmail}")
    public List<AccountView> byOwner(@PathVariable String ownerEmail) {
        return accountService.byOwner(ownerEmail);
    }

    @PostMapping("/{accountNumber}/freeze")
    public void freeze(@PathVariable String accountNumber) {
        accountService.freeze(accountNumber);
    }

    @PostMapping("/{accountNumber}/unfreeze")
    public void unfreeze(@PathVariable String accountNumber) {
        accountService.unfreeze(accountNumber);
    }
}
