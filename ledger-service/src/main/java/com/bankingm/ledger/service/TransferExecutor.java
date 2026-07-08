package com.bankingm.ledger.service;

import com.bankingm.common.kafka.KafkaTopics;
import com.bankingm.ledger.api.TransferRequest;
import com.bankingm.ledger.domain.*;
import com.bankingm.ledger.repository.AccountRepository;
import com.bankingm.ledger.repository.BeneficiaryRepository;
import com.bankingm.ledger.repository.JournalEntryRepository;
import com.bankingm.ledger.repository.OutboxEventRepository;
import com.bankingm.ledger.repository.TransactionRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Separated from {@link TransferService} so that {@code @Transactional}
 * is applied via Spring's proxy: calling this method through the injected
 * bean (rather than {@code this.executeTransfer(...)} within the same
 * class) is required for the proxy to intercept the call and start/commit
 * the transaction.
 */
@Component
public class TransferExecutor {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;
    private final JournalEntryRepository journalEntryRepository;
    private final OutboxEventRepository outboxEventRepository;
    private final AccountBalanceService accountBalanceService;
    private final BeneficiaryRepository beneficiaryRepository;

    public TransferExecutor(AccountRepository accountRepository,
                             TransactionRepository transactionRepository,
                             JournalEntryRepository journalEntryRepository,
                             OutboxEventRepository outboxEventRepository,
                             AccountBalanceService accountBalanceService,
                             BeneficiaryRepository beneficiaryRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
        this.journalEntryRepository = journalEntryRepository;
        this.outboxEventRepository = outboxEventRepository;
        this.accountBalanceService = accountBalanceService;
        this.beneficiaryRepository = beneficiaryRepository;
    }

    @Transactional
    public Transaction executeTransfer(TransferRequest request) {
        Account from = accountRepository.findByAccountNumber(request.fromAccountNumber())
                .orElseThrow(() -> new IllegalArgumentException("Unknown account: " + request.fromAccountNumber()));
        Account to = accountRepository.findByAccountNumber(request.toAccountNumber())
                .orElseThrow(() -> new IllegalArgumentException("Unknown account: " + request.toAccountNumber()));

        if (request.beneficiaryId() != null) {
            Beneficiary beneficiary = beneficiaryRepository.findById(request.beneficiaryId())
                    .orElseThrow(() -> new IllegalArgumentException("Unknown beneficiary: " + request.beneficiaryId()));
            beneficiary.assertTransferAllowed(request.toAccountNumber(), request.amountMinor(), Instant.now());
        }

        from.debit(request.amountMinor());
        to.credit(request.amountMinor());

        Transaction transaction = new Transaction(
                request.idempotencyKey(), from.getId(), to.getId(),
                request.amountMinor(), request.currency());
        transactionRepository.save(transaction);

        journalEntryRepository.save(new JournalEntry(
                transaction.getId(), from.getId(), EntryType.DEBIT, request.amountMinor()));
        journalEntryRepository.save(new JournalEntry(
                transaction.getId(), to.getId(), EntryType.CREDIT, request.amountMinor()));

        accountRepository.save(from);
        accountRepository.save(to);

        outboxEventRepository.save(new OutboxEvent(
                "Transaction", String.valueOf(transaction.getId()), KafkaTopics.TRANSACTION_CREATED,
                """
                {"transactionId":%d,"fromAccountNumber":"%s","toAccountNumber":"%s","amountMinor":%d,"currency":"%s","occurredAt":"%s"}
                """.formatted(transaction.getId(), request.fromAccountNumber(),
                        request.toAccountNumber(), request.amountMinor(), request.currency(), Instant.now())
                        .strip()));

        // Cache is evicted here rather than after commit: if the enclosing
        // transaction later rolls back (e.g. deadlock retry upstream), a
        // stale-but-harmless cache miss on the next read is a fine trade-off
        // for keeping this simple.
        accountBalanceService.evict(from.getAccountNumber());
        accountBalanceService.evict(to.getAccountNumber());

        return transaction;
    }
}
