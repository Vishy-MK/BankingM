package com.bankingm.card.repository;

import com.bankingm.card.domain.Card;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CardRepository extends JpaRepository<Card, Long> {
    List<Card> findByAccountNumber(String accountNumber);
}
