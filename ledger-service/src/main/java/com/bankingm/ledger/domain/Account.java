package com.bankingm.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "accounts")
public class Account {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false, unique = true)
    private String accountNumber;

    @Column(nullable = false)
    private String currency;

    @Column(name = "balance_minor", nullable = false)
    private long balanceMinor;

    // Optimistic lock: any concurrent update to a stale row throws
    // OptimisticLockException, which the transfer service turns into a retry.
    @Version
    private Long version;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AccountStatus status = AccountStatus.ACTIVE;

    // Denormalized reference to auth-service's User by email - not a
    // foreign key, since services own their data independently.
    @Column(name = "owner_email", nullable = false)
    private String ownerEmail = "";

    @Enumerated(EnumType.STRING)
    @Column(name = "account_type", nullable = false)
    private AccountType accountType = AccountType.CHECKING;

    @Column(name = "routing_number", nullable = false)
    private String routingNumber = "021000021";

    @Column(name = "interest_rate_bps", nullable = false)
    private int interestRateBps = 0;

    @Column(name = "daily_limit_minor", nullable = false)
    private long dailyLimitMinor = 500_000L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Account() {
    }

    /** Convenience constructor used by tests/fixtures that don't care about the richer account-opening fields. */
    public Account(String accountNumber, String currency, long initialBalanceMinor) {
        this.accountNumber = accountNumber;
        this.currency = currency;
        this.balanceMinor = initialBalanceMinor;
    }

    public Account(String accountNumber, String currency, long initialBalanceMinor, String ownerEmail,
                    AccountType accountType, int interestRateBps, long dailyLimitMinor) {
        this(accountNumber, currency, initialBalanceMinor);
        this.ownerEmail = ownerEmail;
        this.accountType = accountType;
        this.interestRateBps = interestRateBps;
        this.dailyLimitMinor = dailyLimitMinor;
    }

    public void debit(long amountMinor) {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountFrozenException(accountNumber, status);
        }
        if (amountMinor > balanceMinor) {
            throw new InsufficientFundsException(accountNumber, amountMinor, balanceMinor);
        }
        this.balanceMinor -= amountMinor;
    }

    public void credit(long amountMinor) {
        this.balanceMinor += amountMinor;
    }

    public void freeze() {
        this.status = AccountStatus.FROZEN;
    }

    public void unfreeze() {
        if (status == AccountStatus.CLOSED) {
            throw new IllegalStateException("Cannot unfreeze a closed account");
        }
        this.status = AccountStatus.ACTIVE;
    }

    public Long getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCurrency() {
        return currency;
    }

    public long getBalanceMinor() {
        return balanceMinor;
    }

    public Long getVersion() {
        return version;
    }

    public AccountStatus getStatus() {
        return status;
    }

    public String getOwnerEmail() {
        return ownerEmail;
    }

    public AccountType getAccountType() {
        return accountType;
    }

    public String getRoutingNumber() {
        return routingNumber;
    }

    public int getInterestRateBps() {
        return interestRateBps;
    }

    public long getDailyLimitMinor() {
        return dailyLimitMinor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
