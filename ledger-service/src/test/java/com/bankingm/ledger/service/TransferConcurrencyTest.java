package com.bankingm.ledger.service;

import com.bankingm.ledger.AbstractIntegrationTest;
import com.bankingm.ledger.api.TransferRequest;
import com.bankingm.ledger.domain.Account;
import com.bankingm.ledger.domain.EntryType;
import com.bankingm.ledger.domain.InsufficientFundsException;
import com.bankingm.ledger.domain.JournalEntry;
import com.bankingm.ledger.repository.AccountRepository;
import com.bankingm.ledger.repository.JournalEntryRepository;
import com.bankingm.ledger.repository.TransactionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Proves the ledger stays consistent under concurrent writers: fires
 * hundreds of transfers from a thread pool against a shared pool of
 * accounts and asserts total money in the system is conserved and every
 * transaction's journal entries balance to zero, exactly as they would
 * have to in a real double-entry ledger.
 */
class TransferConcurrencyTest extends AbstractIntegrationTest {

    private static final int ACCOUNT_COUNT = 20;
    private static final long INITIAL_BALANCE_MINOR = 1_000_000L; // 10,000.00
    private static final int CONCURRENT_TRANSFERS = 500;

    @Autowired
    private TransferService transferService;
    @Autowired
    private AccountRepository accountRepository;
    @Autowired
    private TransactionRepository transactionRepository;
    @Autowired
    private JournalEntryRepository journalEntryRepository;

    private List<Account> accounts;

    @BeforeEach
    void seedAccounts() {
        accounts = IntStream.range(0, ACCOUNT_COUNT)
                .mapToObj(i -> accountRepository.save(
                        new Account("ACC-%04d".formatted(i), "USD", INITIAL_BALANCE_MINOR)))
                .toList();
    }

    @Test
    void concurrentTransfersConserveTotalBalanceAndKeepLedgerBalanced() throws InterruptedException {
        long totalBefore = ACCOUNT_COUNT * INITIAL_BALANCE_MINOR;

        ExecutorService pool = Executors.newFixedThreadPool(32);
        var random = ThreadLocalRandom.current();
        List<Callable<Void>> tasks = IntStream.range(0, CONCURRENT_TRANSFERS)
                .<Callable<Void>>mapToObj(i -> () -> {
                    int fromIdx = random.nextInt(ACCOUNT_COUNT);
                    int toIdx;
                    do {
                        toIdx = random.nextInt(ACCOUNT_COUNT);
                    } while (toIdx == fromIdx);

                    long amount = 100 + random.nextInt(5_000); // small amounts, most succeed
                    var request = new TransferRequest(
                            "conc-" + UUID.randomUUID(),
                            accounts.get(fromIdx).getAccountNumber(),
                            accounts.get(toIdx).getAccountNumber(),
                            amount, "USD", null);
                    try {
                        transferService.transfer(request);
                    } catch (InsufficientFundsException ignored) {
                        // Expected under contention as balances drift toward zero;
                        // what matters is that total system balance never leaks.
                    }
                    return null;
                })
                .toList();

        pool.invokeAll(tasks);
        pool.shutdown();
        assertThat(pool.awaitTermination(60, TimeUnit.SECONDS)).isTrue();

        long totalAfter = accountRepository.findAll().stream()
                .mapToLong(Account::getBalanceMinor)
                .sum();
        assertThat(totalAfter).isEqualTo(totalBefore);

        transactionRepository.findAll().forEach(txn -> {
            List<JournalEntry> entries = journalEntryRepository.findByTransactionId(txn.getId());
            long debits = entries.stream().filter(e -> e.getEntryType() == EntryType.DEBIT)
                    .mapToLong(JournalEntry::getAmountMinor).sum();
            long credits = entries.stream().filter(e -> e.getEntryType() == EntryType.CREDIT)
                    .mapToLong(JournalEntry::getAmountMinor).sum();
            assertThat(debits).as("transaction %d must balance", txn.getId()).isEqualTo(credits);
        });
    }

    @Test
    void concurrentIdenticalIdempotencyKeyExecutesExactlyOnce() throws InterruptedException {
        Account from = accounts.get(0);
        Account to = accounts.get(1);
        String key = "dup-" + UUID.randomUUID();
        var request = new TransferRequest(key, from.getAccountNumber(), to.getAccountNumber(), 500, "USD", null);

        int racers = 10;
        ExecutorService pool = Executors.newFixedThreadPool(racers);
        CountDownLatch ready = new CountDownLatch(racers);
        CountDownLatch go = new CountDownLatch(1);
        List<Callable<Long>> tasks = IntStream.range(0, racers)
                .<Callable<Long>>mapToObj(i -> () -> {
                    ready.countDown();
                    go.await();
                    return transferService.transfer(request).transactionId();
                })
                .toList();

        List<Future<Long>> futures = tasks.stream().map(pool::submit).toList();
        ready.await();
        go.countDown();
        List<Long> transactionIds = futures.stream().map(f -> {
            try {
                return f.get();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }).toList();
        pool.shutdown();

        assertThat(transactionIds).allMatch(id -> id.equals(transactionIds.get(0)));

        Account refreshedTo = accountRepository.findByAccountNumber(to.getAccountNumber()).orElseThrow();
        assertThat(refreshedTo.getBalanceMinor()).isEqualTo(INITIAL_BALANCE_MINOR + 500);
    }
}
