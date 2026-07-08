package com.bankingm.ledger.service;

import com.bankingm.ledger.api.AccountDtos.AccountView;
import com.bankingm.ledger.api.AccountDtos.OpenAccountRequest;
import com.bankingm.ledger.domain.Account;
import com.bankingm.ledger.domain.AccountType;
import com.bankingm.ledger.repository.AccountRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.List;

@Service
public class AccountService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final int MAX_ACCOUNT_NUMBER_ATTEMPTS = 5;

    // Simplified pricing: real banks vary this by tier/promotion; a flat
    // rate per account type is enough to demonstrate the field end-to-end.
    private static final int SAVINGS_INTEREST_RATE_BPS = 150;
    private static final int CHECKING_INTEREST_RATE_BPS = 0;

    private final AccountRepository accountRepository;

    public AccountService(AccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Transactional
    public AccountView open(OpenAccountRequest request) {
        int interestRateBps = request.accountType() == AccountType.SAVINGS
                ? SAVINGS_INTEREST_RATE_BPS : CHECKING_INTEREST_RATE_BPS;

        for (int attempt = 1; attempt <= MAX_ACCOUNT_NUMBER_ATTEMPTS; attempt++) {
            try {
                Account account = new Account(
                        generateAccountNumber(), request.currency(), request.initialDepositMinor(),
                        request.ownerEmail(), request.accountType(), interestRateBps, 500_000L);
                accountRepository.save(account);
                return toView(account);
            } catch (DataIntegrityViolationException e) {
                if (attempt == MAX_ACCOUNT_NUMBER_ATTEMPTS) {
                    throw e;
                }
                // Extremely unlikely collision on the random account number; retry with a new one.
            }
        }
        throw new IllegalStateException("unreachable");
    }

    public List<AccountView> byOwner(String ownerEmail) {
        return accountRepository.findByOwnerEmail(ownerEmail).stream().map(this::toView).toList();
    }

    @Transactional
    public void freeze(String accountNumber) {
        account(accountNumber).freeze();
    }

    @Transactional
    public void unfreeze(String accountNumber) {
        account(accountNumber).unfreeze();
    }

    private Account account(String accountNumber) {
        return accountRepository.findByAccountNumber(accountNumber)
                .orElseThrow(() -> new IllegalArgumentException("Unknown account: " + accountNumber));
    }

    private String generateAccountNumber() {
        StringBuilder sb = new StringBuilder(10);
        for (int i = 0; i < 10; i++) {
            sb.append(SECURE_RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    private AccountView toView(Account a) {
        // No held/pending-transaction concept is modeled yet, so available
        // and current balance are the same value today (see README).
        return new AccountView(a.getId(), a.getAccountNumber(), a.getRoutingNumber(), a.getAccountType(),
                a.getCurrency(), a.getBalanceMinor(), a.getBalanceMinor(), a.getInterestRateBps(),
                a.getStatus(), a.getDailyLimitMinor());
    }
}
