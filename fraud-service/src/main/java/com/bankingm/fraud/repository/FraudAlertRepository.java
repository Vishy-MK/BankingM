package com.bankingm.fraud.repository;

import com.bankingm.fraud.domain.FraudAlert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FraudAlertRepository extends JpaRepository<FraudAlert, Long> {
    List<FraudAlert> findByAccountNumberOrderByCreatedAtDesc(String accountNumber);
}
