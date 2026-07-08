package com.bankingm.ledger.repository;

import com.bankingm.ledger.domain.Account;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByAccountNumber(String accountNumber);

    List<Account> findByOwnerEmail(String ownerEmail);
}
