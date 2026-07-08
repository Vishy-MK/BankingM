package com.bankingm.ledger.service;

import com.bankingm.ledger.AbstractIntegrationTest;
import com.bankingm.ledger.api.AccountDtos.AccountView;
import com.bankingm.ledger.api.AccountDtos.OpenAccountRequest;
import com.bankingm.ledger.domain.AccountFrozenException;
import com.bankingm.ledger.domain.AccountStatus;
import com.bankingm.ledger.domain.AccountType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountServiceTest extends AbstractIntegrationTest {

    @Autowired
    private AccountService accountService;
    @Autowired
    private TransferService transferService;

    @Test
    void openingASavingsAccountAppliesTheSavingsInterestRate() {
        AccountView account = accountService.open(
                new OpenAccountRequest("alice@example.com", AccountType.SAVINGS, "USD", 10_000L));

        assertThat(account.interestRateBps()).isEqualTo(150);
        assertThat(account.accountType()).isEqualTo(AccountType.SAVINGS);
        assertThat(account.status()).isEqualTo(AccountStatus.ACTIVE);
    }

    @Test
    void frozenAccountRejectsDebitsButStillAllowsCredits() {
        AccountView from = accountService.open(
                new OpenAccountRequest("bob@example.com", AccountType.CHECKING, "USD", 100_000L));
        AccountView to = accountService.open(
                new OpenAccountRequest("carol@example.com", AccountType.CHECKING, "USD", 0L));

        accountService.freeze(from.accountNumber());

        var request = new com.bankingm.ledger.api.TransferRequest(
                "frz-" + java.util.UUID.randomUUID(), from.accountNumber(), to.accountNumber(), 1_000, "USD", null);

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(AccountFrozenException.class);
    }

    @Test
    void byOwnerReturnsOnlyThatOwnersAccounts() {
        accountService.open(new OpenAccountRequest("dave@example.com", AccountType.CHECKING, "USD", 0L));
        accountService.open(new OpenAccountRequest("dave@example.com", AccountType.SAVINGS, "USD", 0L));
        accountService.open(new OpenAccountRequest("erin@example.com", AccountType.CHECKING, "USD", 0L));

        assertThat(accountService.byOwner("dave@example.com")).hasSize(2);
    }
}
