package com.bankingm.ledger.service;

import com.bankingm.ledger.api.AccountBalanceView;
import com.bankingm.ledger.domain.Account;
import com.bankingm.ledger.repository.AccountRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;

/**
 * Balance reads are far more frequent than transfers in a real banking
 * workload, so they're cached in Redis. Cache correctness relies entirely on
 * {@link #evict(String)} being called for every account touched by a write -
 * {@link TransferExecutor} does this for both legs of a transfer immediately
 * after the ledger mutation.
 */
@Service
public class AccountBalanceService {

    private final AccountRepository accountRepository;

    public AccountBalanceService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Cacheable(value = "accountBalance", key = "#accountNumber")
    public AccountBalanceView getBalance(String accountNumber) {
        Account account = accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Unknown account: " + accountNumber));
        return new AccountBalanceView(account.getAccountNumber(), account.getCurrency(), account.getBalanceMinor());
    }

    @CacheEvict(value = "accountBalance", key = "#accountNumber")
    public void evict(String accountNumber) {
        // Intentionally empty - eviction is the side effect of the annotation.
    }
}
