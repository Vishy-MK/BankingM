package com.bankingm.ledger.service;

import com.bankingm.ledger.api.BeneficiaryDtos.AddBeneficiaryRequest;
import com.bankingm.ledger.api.BeneficiaryDtos.BeneficiaryView;
import com.bankingm.ledger.domain.Beneficiary;
import com.bankingm.ledger.repository.BeneficiaryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Real banks never let a transfer go to an arbitrary account: adding a
 * beneficiary requires OTP verification, and even after verification the
 * beneficiary can't receive money until a cooling-off period elapses (see
 * {@link Beneficiary#assertTransferAllowed}). This is the single biggest
 * deterrent against "add beneficiary, immediately drain the account"
 * account-takeover fraud.
 */
@Service
public class BeneficiaryService {

    private static final Logger log = LoggerFactory.getLogger(BeneficiaryService.class);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final BeneficiaryRepository beneficiaryRepository;
    private final Duration otpTtl;
    private final Duration coolingOffPeriod;
    private final boolean demoMode;

    public BeneficiaryService(BeneficiaryRepository beneficiaryRepository,
                               @Value("${bankingm.beneficiary.otp-ttl-minutes:5}") long otpTtlMinutes,
                               @Value("${bankingm.beneficiary.cooling-off-hours:24}") long coolingOffHours,
                               @Value("${bankingm.beneficiary.demo-mode:false}") boolean demoMode) {
        this.beneficiaryRepository = beneficiaryRepository;
        this.otpTtl = Duration.ofMinutes(otpTtlMinutes);
        this.coolingOffPeriod = Duration.ofHours(coolingOffHours);
        this.demoMode = demoMode;
    }

    @Transactional
    public BeneficiaryView add(AddBeneficiaryRequest request) {
        if (beneficiaryRepository.findByOwnerAccountNumberAndBeneficiaryAccountNumber(
                request.ownerAccountNumber(), request.beneficiaryAccountNumber()).isPresent()) {
            throw new IllegalArgumentException("Beneficiary already added");
        }

        String otp = generateOtp();
        Beneficiary beneficiary = new Beneficiary(
                request.ownerAccountNumber(), request.beneficiaryAccountNumber(), request.nickname(),
                request.dailyLimitMinor(), otp, Instant.now().plus(otpTtl));
        beneficiaryRepository.save(beneficiary);

        // No SMS/email provider wired up (see notification-service) - this
        // simulates OTP delivery the same way that service simulates alerts.
        log.info("[SIMULATED SMS] OTP for beneficiary verification (owner={}, beneficiary={}): {}",
                request.ownerAccountNumber(), request.beneficiaryAccountNumber(), otp);

        return toView(beneficiary, demoMode ? otp : null);
    }

    @Transactional
    public BeneficiaryView verify(Long beneficiaryId, String otp) {
        Beneficiary beneficiary = beneficiaryRepository.findById(beneficiaryId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown beneficiary: " + beneficiaryId));
        beneficiary.verify(otp, Instant.now(), coolingOffPeriod);
        return toView(beneficiary, null);
    }

    public List<BeneficiaryView> byOwner(String ownerAccountNumber) {
        return beneficiaryRepository.findByOwnerAccountNumber(ownerAccountNumber).stream()
                .map(b -> toView(b, null))
                .toList();
    }

    private String generateOtp() {
        return String.valueOf(100000 + SECURE_RANDOM.nextInt(900000));
    }

    private BeneficiaryView toView(Beneficiary b, String devOtp) {
        return new BeneficiaryView(b.getId(), b.getOwnerAccountNumber(), b.getBeneficiaryAccountNumber(),
                b.getNickname(), b.getStatus(), b.getDailyLimitMinor(), b.getActiveAt(), devOtp);
    }
}
