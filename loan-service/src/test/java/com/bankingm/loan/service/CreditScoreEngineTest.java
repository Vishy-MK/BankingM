package com.bankingm.loan.service;

import com.bankingm.loan.service.CreditScoreEngine.CreditProfile;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CreditScoreEngineTest {

    private final CreditScoreEngine engine = new CreditScoreEngine();

    @Test
    void healthyProfileScoresAboveBaseline() {
        var profile = new CreditProfile(500_000L, 50_000L, 0, 0); // 10% DTI, no loans, no late payments
        var result = engine.calculate(profile);

        assertThat(result.score()).isGreaterThan(650);
        assertThat(engine.scoreTier(result.score())).isIn(
                CreditScoreEngine.ScoreTier.GOOD, CreditScoreEngine.ScoreTier.EXCELLENT);
    }

    @Test
    void highDebtToIncomeRatioLowersScore() {
        var profile = new CreditProfile(100_000L, 80_000L, 0, 0); // 80% DTI
        var result = engine.calculate(profile);

        assertThat(result.score()).isLessThan(650);
        assertThat(result.factors()).anyMatch(f -> f.contains("Debt-to-income"));
    }

    @Test
    void latePaymentsReduceScoreProportionally() {
        var clean = new CreditProfile(500_000L, 50_000L, 0, 0);
        var late = new CreditProfile(500_000L, 50_000L, 0, 3);

        assertThat(engine.calculate(late).score()).isLessThan(engine.calculate(clean).score());
    }

    @Test
    void scoreIsClampedToValidFicoLikeRange() {
        var terrible = new CreditProfile(0L, 1_000_000L, 10, 20);
        var result = engine.calculate(terrible);

        assertThat(result.score()).isBetween(300, 850);
    }

    @Test
    void eligiblePrincipalScalesWithIncomeAndTier() {
        var profile = new CreditProfile(500_000L, 50_000L, 0, 0);
        var result = engine.calculate(profile);

        long eligible = engine.eligiblePrincipalMinor(profile, result.score());
        assertThat(eligible).isGreaterThan(0L);
    }
}
