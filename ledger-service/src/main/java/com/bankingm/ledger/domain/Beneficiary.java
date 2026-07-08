package com.bankingm.ledger.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "beneficiaries")
public class Beneficiary {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_account_number", nullable = false)
    private String ownerAccountNumber;

    @Column(name = "beneficiary_account_number", nullable = false)
    private String beneficiaryAccountNumber;

    private String nickname;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private BeneficiaryStatus status = BeneficiaryStatus.PENDING_VERIFICATION;

    @Column(name = "daily_limit_minor", nullable = false)
    private long dailyLimitMinor;

    @Column(name = "otp_code")
    private String otpCode;

    @Column(name = "otp_expires_at")
    private Instant otpExpiresAt;

    @Column(name = "verified_at")
    private Instant verifiedAt;

    // When the beneficiary becomes eligible to actually receive a transfer -
    // set to (verifiedAt + cooling-off period), not at verification time.
    @Column(name = "active_at")
    private Instant activeAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    protected Beneficiary() {
    }

    public Beneficiary(String ownerAccountNumber, String beneficiaryAccountNumber, String nickname,
                        long dailyLimitMinor, String otpCode, Instant otpExpiresAt) {
        this.ownerAccountNumber = ownerAccountNumber;
        this.beneficiaryAccountNumber = beneficiaryAccountNumber;
        this.nickname = nickname;
        this.dailyLimitMinor = dailyLimitMinor;
        this.otpCode = otpCode;
        this.otpExpiresAt = otpExpiresAt;
    }

    public void verify(String suppliedOtp, Instant now, java.time.Duration coolingOffPeriod) {
        if (status != BeneficiaryStatus.PENDING_VERIFICATION) {
            throw new IllegalStateException("Beneficiary is not pending verification");
        }
        if (otpExpiresAt.isBefore(now)) {
            throw new BeneficiaryVerificationException("OTP has expired");
        }
        if (!otpCode.equals(suppliedOtp)) {
            throw new BeneficiaryVerificationException("Incorrect OTP");
        }
        this.status = BeneficiaryStatus.ACTIVE;
        this.verifiedAt = now;
        this.activeAt = now.plus(coolingOffPeriod);
        this.otpCode = null;
    }

    public void assertTransferAllowed(String toAccountNumber, long amountMinor, Instant now) {
        if (status != BeneficiaryStatus.ACTIVE) {
            throw new BeneficiaryNotEligibleException("Beneficiary is not verified/active");
        }
        if (!beneficiaryAccountNumber.equals(toAccountNumber)) {
            throw new IllegalArgumentException("Beneficiary account number mismatch");
        }
        if (activeAt.isAfter(now)) {
            throw new BeneficiaryCoolingOffException(
                    "Beneficiary is still in its cooling-off period until " + activeAt);
        }
        if (amountMinor > dailyLimitMinor) {
            throw new BeneficiaryDailyLimitExceededException(
                    "Amount %d exceeds beneficiary daily limit %d".formatted(amountMinor, dailyLimitMinor));
        }
    }

    public Long getId() {
        return id;
    }

    public String getOwnerAccountNumber() {
        return ownerAccountNumber;
    }

    public String getBeneficiaryAccountNumber() {
        return beneficiaryAccountNumber;
    }

    public String getNickname() {
        return nickname;
    }

    public BeneficiaryStatus getStatus() {
        return status;
    }

    public long getDailyLimitMinor() {
        return dailyLimitMinor;
    }

    public Instant getActiveAt() {
        return activeAt;
    }
}
