package com.bankingm.ledger.api;

import com.bankingm.ledger.domain.BeneficiaryStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;

public final class BeneficiaryDtos {

    private BeneficiaryDtos() {
    }

    public record AddBeneficiaryRequest(
            @NotBlank String ownerAccountNumber,
            @NotBlank String beneficiaryAccountNumber,
            String nickname,
            @Positive long dailyLimitMinor) {
    }

    public record VerifyBeneficiaryRequest(@NotBlank String otp) {
    }

    public record BeneficiaryView(
            Long id, String ownerAccountNumber, String beneficiaryAccountNumber,
            String nickname, BeneficiaryStatus status, long dailyLimitMinor, java.time.Instant activeAt,
            // Only populated when bankingm.beneficiary.demo-mode=true (see
            // application.yml) - no SMS/email provider is wired up, so demo
            // deployments surface the OTP here instead of only logging it.
            // Never enable demo-mode in anything resembling production.
            String devOtp) {
    }
}
