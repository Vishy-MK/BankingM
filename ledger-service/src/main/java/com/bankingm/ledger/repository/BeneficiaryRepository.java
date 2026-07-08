package com.bankingm.ledger.repository;

import com.bankingm.ledger.domain.Beneficiary;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BeneficiaryRepository extends JpaRepository<Beneficiary, Long> {
    List<Beneficiary> findByOwnerAccountNumber(String ownerAccountNumber);

    Optional<Beneficiary> findByOwnerAccountNumberAndBeneficiaryAccountNumber(
            String ownerAccountNumber, String beneficiaryAccountNumber);
}
