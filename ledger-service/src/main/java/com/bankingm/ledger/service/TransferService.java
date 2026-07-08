package com.bankingm.ledger.service;

import com.bankingm.ledger.api.TransferRequest;
import com.bankingm.ledger.api.TransferResponse;
import com.bankingm.ledger.domain.Account;
import com.bankingm.ledger.domain.Transaction;
import com.bankingm.ledger.repository.TransactionRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

/**
 * Core transaction engine entry point. Two correctness guarantees are
 * enforced here:
 *
 * <ol>
 *   <li><b>Idempotency</b>: {@code transactions.idempotency_key} has a unique
 *       constraint. A retried request (same key) either finds the prior result
 *       on the fast path, or loses a race on the constraint and is retried as
 *       a replay lookup - it never double-executes a transfer.</li>
 *   <li><b>Concurrency safety</b>: {@link Account#getVersion()} is a JPA
 *       {@code @Version} column. Optimistic locking takes no DB row locks
 *       during the transaction (unlike {@code SELECT ... FOR UPDATE}), so
 *       there is no deadlock risk from lock ordering - instead, two
 *       concurrent transfers touching the same account will cause one to
 *       fail at commit with {@link ObjectOptimisticLockingFailureException};
 *       that attempt is retried here with the balance re-read from a fresh
 *       row.</li>
 * </ol>
 *
 * The actual DB work happens in {@link TransferExecutor}, a separate bean,
 * because {@code @Transactional} on a method self-invoked from within this
 * class would silently not apply (Spring proxies only intercept calls made
 * through the bean reference).
 */
@Service
public class TransferService {

    private static final Logger log = LoggerFactory.getLogger(TransferService.class);
    private static final int MAX_RETRIES = 5;

    private final TransactionRepository transactionRepository;
    private final TransferExecutor transferExecutor;

    public TransferService(TransactionRepository transactionRepository, TransferExecutor transferExecutor) {
        this.transactionRepository = transactionRepository;
        this.transferExecutor = transferExecutor;
    }

    public TransferResponse transfer(TransferRequest request) {
        var existing = transactionRepository.findByIdempotencyKey(request.idempotencyKey());
        if (existing.isPresent()) {
            return toResponse(existing.get(), true);
        }

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                Transaction txn = transferExecutor.executeTransfer(request);
                return toResponse(txn, false);
            } catch (ObjectOptimisticLockingFailureException e) {
                log.debug("Optimistic lock conflict on attempt {} for idempotencyKey={}",
                        attempt, request.idempotencyKey());
                if (attempt == MAX_RETRIES) {
                    throw e;
                }
            } catch (DataIntegrityViolationException e) {
                // Lost the race on the idempotency-key unique constraint: another
                // thread with the same key committed first. Return its result.
                return transactionRepository.findByIdempotencyKey(request.idempotencyKey())
                        .map(t -> toResponse(t, true))
                        .orElseThrow(() -> e);
            }
        }
        throw new IllegalStateException("unreachable");
    }

    private TransferResponse toResponse(Transaction transaction, boolean replayed) {
        return new TransferResponse(transaction.getId(), transaction.getIdempotencyKey(),
                transaction.getStatus(), replayed);
    }
}
