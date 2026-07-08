package com.bankingm.card.domain;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardTest {

    private Card newCard() {
        return new Card("ACC-1", "**** **** **** 1234", "hash", CardType.DEBIT,
                "pinhash", 50_000L, Instant.now().plusSeconds(3600));
    }

    @Test
    void freezeThenUnfreezeReturnsToActive() {
        Card card = newCard();
        card.freeze();
        assertThatCode(card::unfreeze).doesNotThrowAnyException();
        assertThatCode(card::freeze).doesNotThrowAnyException(); // active again, can re-freeze
    }

    @Test
    void cannotFreezeAnAlreadyFrozenCard() {
        Card card = newCard();
        card.freeze();
        assertThatThrownBy(card::freeze).isInstanceOf(CardStateException.class);
    }

    @Test
    void cannotUnfreezeACardThatIsNotFrozen() {
        Card card = newCard();
        assertThatThrownBy(card::unfreeze).isInstanceOf(CardStateException.class);
    }

    @Test
    void reportingLostBlocksTheCardPermanently() {
        Card card = newCard();
        card.reportLost();

        assertThatThrownBy(card::freeze).isInstanceOf(CardStateException.class);
        assertThatThrownBy(card::unfreeze).isInstanceOf(CardStateException.class);
        assertThatThrownBy(() -> card.setDailyLimit(1_000)).isInstanceOf(CardStateException.class);
        assertThatThrownBy(() -> card.changePin("newhash")).isInstanceOf(CardStateException.class);
    }

    @Test
    void aReplacedCardCannotBeReportedLostAgain() {
        Card card = newCard();
        card.markReplacedBy(999L);
        assertThatThrownBy(card::reportLost).isInstanceOf(CardStateException.class);
    }

    @Test
    void frozenCardCanStillHaveLimitAndPinChanged() {
        Card card = newCard();
        card.freeze();
        assertThatCode(() -> card.setDailyLimit(10_000)).doesNotThrowAnyException();
        assertThatCode(() -> card.changePin("newhash")).doesNotThrowAnyException();
    }
}
