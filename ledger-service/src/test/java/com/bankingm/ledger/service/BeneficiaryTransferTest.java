package com.bankingm.ledger.service;

import com.bankingm.ledger.AbstractIntegrationTest;
import com.bankingm.ledger.api.BeneficiaryDtos.AddBeneficiaryRequest;
import com.bankingm.ledger.api.BeneficiaryDtos.BeneficiaryView;
import com.bankingm.ledger.api.TransferRequest;
import com.bankingm.ledger.domain.Account;
import com.bankingm.ledger.domain.BeneficiaryCoolingOffException;
import com.bankingm.ledger.domain.BeneficiaryNotEligibleException;
import com.bankingm.ledger.repository.AccountRepository;
import com.bankingm.ledger.repository.BeneficiaryRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration-level proof that the transfer path actually enforces
 * beneficiary rules end to end. The "cooling-off period has elapsed"
 * happy path is covered separately by {@link com.bankingm.ledger.domain.BeneficiaryTest},
 * which exercises {@code Beneficiary.assertTransferAllowed} directly with a
 * synthetic "now" instead of waiting out a real 24h window.
 */
class BeneficiaryTransferTest extends AbstractIntegrationTest {

    @Autowired
    private BeneficiaryService beneficiaryService;
    @Autowired
    private BeneficiaryRepository beneficiaryRepository;
    @Autowired
    private TransferService transferService;
    @Autowired
    private AccountRepository accountRepository;

    @Test
    void transferToUnverifiedBeneficiaryIsRejected() {
        Account from = accountRepository.save(new Account("BEN-FROM-1", "USD", 100_000L));
        Account to = accountRepository.save(new Account("BEN-TO-1", "USD", 0L));

        BeneficiaryView beneficiary = beneficiaryService.add(
                new AddBeneficiaryRequest(from.getAccountNumber(), to.getAccountNumber(), "Friend", 50_000L));

        var request = new TransferRequest("ben-" + UUID.randomUUID(), from.getAccountNumber(),
                to.getAccountNumber(), 1_000, "USD", beneficiary.id());

        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(BeneficiaryNotEligibleException.class);
    }

    @Test
    void transferImmediatelyAfterVerificationIsRejectedByCoolingOffPeriod() {
        Account from = accountRepository.save(new Account("BEN-FROM-2", "USD", 100_000L));
        Account to = accountRepository.save(new Account("BEN-TO-2", "USD", 0L));

        BeneficiaryView beneficiary = beneficiaryService.add(
                new AddBeneficiaryRequest(from.getAccountNumber(), to.getAccountNumber(), "Friend", 50_000L));
        beneficiaryService.verify(beneficiary.id(), extractOtp(beneficiary.id()));

        var request = new TransferRequest("ben-" + UUID.randomUUID(), from.getAccountNumber(),
                to.getAccountNumber(), 1_000, "USD", beneficiary.id());

        // Default cooling-off is 24h (see application.yml); verification just
        // happened, so the transfer must still be blocked.
        assertThatThrownBy(() -> transferService.transfer(request))
                .isInstanceOf(BeneficiaryCoolingOffException.class);
    }

    // otpCode has no production getter (it shouldn't be exposed outside
    // BeneficiaryService); read it via reflection purely for this test.
    private String extractOtp(Long beneficiaryId) {
        return beneficiaryRepository.findById(beneficiaryId).map(b -> {
            try {
                var field = b.getClass().getDeclaredField("otpCode");
                field.setAccessible(true);
                return (String) field.get(b);
            } catch (ReflectiveOperationException e) {
                throw new RuntimeException(e);
            }
        }).orElseThrow();
    }
}
