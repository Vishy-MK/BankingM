package com.bankingm.ledger.repository;

import com.bankingm.ledger.domain.JournalEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JournalEntryRepository extends JpaRepository<JournalEntry, Long> {
    List<JournalEntry> findByTransactionId(Long transactionId);

    List<JournalEntry> findByAccountId(Long accountId);
}
