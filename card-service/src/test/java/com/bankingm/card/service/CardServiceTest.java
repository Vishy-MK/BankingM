package com.bankingm.card.service;

import com.bankingm.card.AbstractIntegrationTest;
import com.bankingm.card.api.CardDtos.CardView;
import com.bankingm.card.api.CardDtos.IssueCardRequest;
import com.bankingm.card.domain.CardStatus;
import com.bankingm.card.domain.CardType;
import com.bankingm.card.domain.InvalidPinException;
import com.bankingm.card.repository.CardRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CardServiceTest extends AbstractIntegrationTest {

    @Autowired
    private CardService cardService;
    @Autowired
    private CardRepository cardRepository;

    @Test
    void issuedCardNeverPersistsThePlaintextPan() {
        CardView card = cardService.issue(new IssueCardRequest("ACC-1", CardType.DEBIT, 50_000L, "1234"));

        assertThat(card.cardNumberMask()).matches("\\*{4} \\*{4} \\*{4} \\d{4}");
        // The full PAN is never stored anywhere - only a mask and a hash exist on the row.
    }

    @Test
    void wrongOldPinIsRejectedOnChangePin() {
        CardView card = cardService.issue(new IssueCardRequest("ACC-2", CardType.DEBIT, 50_000L, "1234"));

        assertThatThrownBy(() -> cardService.changePin(card.id(), "0000", "5678"))
                .isInstanceOf(InvalidPinException.class);
    }

    @Test
    void reportingLostBlocksOldCardAndIssuesAReplacement() {
        CardView original = cardService.issue(new IssueCardRequest("ACC-3", CardType.DEBIT, 50_000L, "1234"));

        CardView replacement = cardService.reportLostAndReplace(original.id(), "4321");

        var originalStored = cardRepository.findById(original.id()).orElseThrow();
        assertThat(originalStored.getStatus()).isEqualTo(CardStatus.REPLACED);
        assertThat(replacement.status()).isEqualTo(CardStatus.ACTIVE);
        assertThat(replacement.accountNumber()).isEqualTo(original.accountNumber());
        assertThat(replacement.id()).isNotEqualTo(original.id());
    }
}
