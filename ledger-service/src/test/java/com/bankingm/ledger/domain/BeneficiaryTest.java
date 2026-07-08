package com.bankingm.ledger.domain;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BeneficiaryTest {

    private static final Duration COOLING_OFF = Duration.ofHours(24);

    @Test
    void transferIsRejectedWhileCoolingOffPeriodIsStillActive() {
        Instant now = Instant.now();
        Beneficiary beneficiary = new Beneficiary("OWN-1", "BEN-1", "Friend", 50_000L, "123456", now.plusSeconds(300));
        beneficiary.verify("123456", now, COOLING_OFF);

        assertThatThrownBy(() -> beneficiary.assertTransferAllowed("BEN-1", 1_000, now.plusSeconds(10)))
                .isInstanceOf(BeneficiaryCoolingOffException.class);
    }

    @Test
    void transferIsAllowedOnceCoolingOffPeriodHasElapsed() {
        Instant now = Instant.now();
        Beneficiary beneficiary = new Beneficiary("OWN-1", "BEN-1", "Friend", 50_000L, "123456", now.plusSeconds(300));
        beneficiary.verify("123456", now, COOLING_OFF);

        Instant afterCoolingOff = now.plus(COOLING_OFF).plusSeconds(1);

        assertThatCode(() -> beneficiary.assertTransferAllowed("BEN-1", 1_000, afterCoolingOff))
                .doesNotThrowAnyException();
    }

    @Test
    void transferAboveDailyLimitIsRejectedEvenAfterCoolingOff() {
        Instant now = Instant.now();
        Beneficiary beneficiary = new Beneficiary("OWN-1", "BEN-1", "Friend", 50_000L, "123456", now.plusSeconds(300));
        beneficiary.verify("123456", now, COOLING_OFF);
        Instant afterCoolingOff = now.plus(COOLING_OFF).plusSeconds(1);

        assertThatThrownBy(() -> beneficiary.assertTransferAllowed("BEN-1", 60_000, afterCoolingOff))
                .isInstanceOf(BeneficiaryDailyLimitExceededException.class);
    }

    @Test
    void verifyingWithWrongOtpFails() {
        Instant now = Instant.now();
        Beneficiary beneficiary = new Beneficiary("OWN-1", "BEN-1", "Friend", 50_000L, "123456", now.plusSeconds(300));

        assertThatThrownBy(() -> beneficiary.verify("000000", now, COOLING_OFF))
                .isInstanceOf(BeneficiaryVerificationException.class);
    }

    @Test
    void verifyingWithExpiredOtpFails() {
        Instant now = Instant.now();
        Beneficiary beneficiary = new Beneficiary("OWN-1", "BEN-1", "Friend", 50_000L, "123456", now.minusSeconds(1));

        assertThatThrownBy(() -> beneficiary.verify("123456", now, COOLING_OFF))
                .isInstanceOf(BeneficiaryVerificationException.class);
    }
}
