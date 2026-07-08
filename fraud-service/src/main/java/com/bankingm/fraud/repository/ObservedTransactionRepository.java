package com.bankingm.fraud.repository;

import com.bankingm.fraud.domain.ObservedTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;

public interface ObservedTransactionRepository extends JpaRepository<ObservedTransaction, Long> {
    List<ObservedTransaction> findByAccountNumberAndOccurredAtAfter(String accountNumber, Instant since);
}
