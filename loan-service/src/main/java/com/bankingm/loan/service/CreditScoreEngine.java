package com.bankingm.loan.service;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Deterministic credit scoring, deliberately not an ML model - same
 * reasoning as {@code fraud-service}'s rules engine: a loan decision must be
 * explainable to the applicant and to a regulator. Score is modeled on a
 * FICO-like 300-850 scale; each factor's contribution is named so a
 * rejection reason is always a human-readable sentence, not a number.
 */
@Component
public class CreditScoreEngine {

    private static final int BASE_SCORE = 650;
    private static final int MIN_SCORE = 300;
    private static final int MAX_SCORE = 850;

    public record CreditProfile(
            long monthlyIncomeMinor, long monthlyDebtMinor, int existingLoansCount, int latePaymentsCount) {
    }

    public record ScoreResult(int score, List<String> factors) {
    }

    public ScoreResult calculate(CreditProfile profile) {
        List<String> factors = new ArrayList<>();
        int score = BASE_SCORE;

        score += debtToIncomeAdjustment(profile, factors);
        score += existingLoansAdjustment(profile, factors);
        score += latePaymentsAdjustment(profile, factors);

        int clamped = Math.max(MIN_SCORE, Math.min(MAX_SCORE, score));
        if (factors.isEmpty()) {
            factors.add("No adverse or favorable factors beyond baseline");
        }
        return new ScoreResult(clamped, factors);
    }

    /** Simple affordability rule: eligible principal is capped at a multiple of monthly income, scaled by score tier. */
    public long eligiblePrincipalMinor(CreditProfile profile, int score) {
        double multiplier = switch (scoreTier(score)) {
            case EXCELLENT -> 24.0;
            case GOOD -> 15.0;
            case FAIR -> 8.0;
            case POOR -> 0.0;
        };
        return Math.round(profile.monthlyIncomeMinor() * multiplier);
    }

    public enum ScoreTier {
        EXCELLENT, GOOD, FAIR, POOR
    }

    public ScoreTier scoreTier(int score) {
        if (score >= 750) return ScoreTier.EXCELLENT;
        if (score >= 670) return ScoreTier.GOOD;
        if (score >= 580) return ScoreTier.FAIR;
        return ScoreTier.POOR;
    }

    private int debtToIncomeAdjustment(CreditProfile profile, List<String> factors) {
        if (profile.monthlyIncomeMinor() <= 0) {
            factors.add("No reported income");
            return -150;
        }
        double ratio = (double) profile.monthlyDebtMinor() / profile.monthlyIncomeMinor();
        if (ratio > 0.5) {
            factors.add("Debt-to-income ratio %.0f%% exceeds 50%%".formatted(ratio * 100));
            return -100;
        }
        if (ratio > 0.3) {
            factors.add("Debt-to-income ratio %.0f%% exceeds 30%%".formatted(ratio * 100));
            return -50;
        }
        factors.add("Healthy debt-to-income ratio (%.0f%%)".formatted(ratio * 100));
        return 30;
    }

    private int existingLoansAdjustment(CreditProfile profile, List<String> factors) {
        if (profile.existingLoansCount() > 1) {
            int penalty = -20 * (profile.existingLoansCount() - 1);
            factors.add("%d existing loans on record".formatted(profile.existingLoansCount()));
            return penalty;
        }
        return 0;
    }

    private int latePaymentsAdjustment(CreditProfile profile, List<String> factors) {
        if (profile.latePaymentsCount() > 0) {
            factors.add("%d late payment(s) on record".formatted(profile.latePaymentsCount()));
            return -40 * profile.latePaymentsCount();
        }
        return 0;
    }
}
