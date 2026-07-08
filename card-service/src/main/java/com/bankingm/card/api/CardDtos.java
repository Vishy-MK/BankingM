package com.bankingm.card.api;

import com.bankingm.card.domain.CardStatus;
import com.bankingm.card.domain.CardType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public final class CardDtos {

    private CardDtos() {
    }

    public record IssueCardRequest(
            @NotBlank String accountNumber,
            @NotNull CardType cardType,
            @Positive long dailyLimitMinor,
            @Pattern(regexp = "\\d{4}", message = "PIN must be exactly 4 digits") String initialPin) {
    }

    public record ChangePinRequest(
            @Pattern(regexp = "\\d{4}") String oldPin,
            @Pattern(regexp = "\\d{4}") String newPin) {
    }

    public record SetDailyLimitRequest(@Positive long dailyLimitMinor) {
    }

    public record CardView(
            Long id, String accountNumber, String cardNumberMask, CardType cardType,
            CardStatus status, long dailyLimitMinor) {
    }
}
