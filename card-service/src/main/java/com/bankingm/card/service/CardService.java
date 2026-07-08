package com.bankingm.card.service;

import com.bankingm.card.api.CardDtos.CardView;
import com.bankingm.card.api.CardDtos.IssueCardRequest;
import com.bankingm.card.domain.Card;
import com.bankingm.card.domain.InvalidPinException;
import com.bankingm.card.repository.CardRepository;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;

/**
 * The full card number (PAN) is generated, used once to derive a mask and a
 * lookup hash, and then discarded - it is never persisted or logged. This
 * mirrors how a real issuer keeps PANs out of application databases
 * entirely, reducing PCI-DSS scope.
 */
@Service
public class CardService {

    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final CardRepository cardRepository;
    private final BCryptPasswordEncoder passwordEncoder;

    public CardService(CardRepository cardRepository, BCryptPasswordEncoder passwordEncoder) {
        this.cardRepository = cardRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public CardView issue(IssueCardRequest request) {
        String pan = generatePan();
        Card card = new Card(
                request.accountNumber(),
                "**** **** **** " + pan.substring(pan.length() - 4),
                sha256Hex(pan),
                request.cardType(),
                passwordEncoder.encode(request.initialPin()),
                request.dailyLimitMinor(),
                Instant.now().plus(4 * 365L, ChronoUnit.DAYS));
        cardRepository.save(card);
        return toView(card);
    }

    @Transactional
    public void freeze(Long cardId) {
        card(cardId).freeze();
    }

    @Transactional
    public void unfreeze(Long cardId) {
        card(cardId).unfreeze();
    }

    @Transactional
    public void setDailyLimit(Long cardId, long dailyLimitMinor) {
        card(cardId).setDailyLimit(dailyLimitMinor);
    }

    @Transactional
    public void changePin(Long cardId, String oldPin, String newPin) {
        Card card = card(cardId);
        if (!passwordEncoder.matches(oldPin, card.getPinHash())) {
            throw new InvalidPinException("Current PIN is incorrect");
        }
        card.changePin(passwordEncoder.encode(newPin));
    }

    /** Blocks the lost card and issues a fresh one linked to the same account with the same limit. */
    @Transactional
    public CardView reportLostAndReplace(Long cardId, String newPin) {
        Card lostCard = card(cardId);
        lostCard.reportLost();

        CardView replacement = issue(new IssueCardRequest(
                lostCard.getAccountNumber(), lostCard.getCardType(), lostCard.getDailyLimitMinor(), newPin));
        lostCard.markReplacedBy(replacement.id());
        return replacement;
    }

    private Card card(Long cardId) {
        return cardRepository.findById(cardId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown card: " + cardId));
    }

    private String generatePan() {
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) {
            sb.append(SECURE_RANDOM.nextInt(10));
        }
        return sb.toString();
    }

    private String sha256Hex(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private CardView toView(Card card) {
        return new CardView(card.getId(), card.getAccountNumber(), card.getCardNumberMask(),
                card.getCardType(), card.getStatus(), card.getDailyLimitMinor());
    }
}
