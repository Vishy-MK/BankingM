package com.bankingm.card.domain;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "cards")
public class Card {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_number", nullable = false)
    private String accountNumber;

    @Column(name = "card_number_mask", nullable = false)
    private String cardNumberMask;

    @Column(name = "card_number_hash", nullable = false, unique = true)
    private String cardNumberHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "card_type", nullable = false)
    private CardType cardType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CardStatus status = CardStatus.ACTIVE;

    @Column(name = "pin_hash", nullable = false)
    private String pinHash;

    @Column(name = "daily_limit_minor", nullable = false)
    private long dailyLimitMinor;

    @Column(name = "replaced_by_card_id")
    private Long replacedByCardId;

    @Column(name = "issued_at", nullable = false, updatable = false)
    private Instant issuedAt = Instant.now();

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    protected Card() {
    }

    public Card(String accountNumber, String cardNumberMask, String cardNumberHash, CardType cardType,
                String pinHash, long dailyLimitMinor, Instant expiresAt) {
        this.accountNumber = accountNumber;
        this.cardNumberMask = cardNumberMask;
        this.cardNumberHash = cardNumberHash;
        this.cardType = cardType;
        this.pinHash = pinHash;
        this.dailyLimitMinor = dailyLimitMinor;
        this.expiresAt = expiresAt;
    }

    public void freeze() {
        requireStatus(CardStatus.ACTIVE, "freeze");
        this.status = CardStatus.FROZEN;
    }

    public void unfreeze() {
        requireStatus(CardStatus.FROZEN, "unfreeze");
        this.status = CardStatus.ACTIVE;
    }

    public void setDailyLimit(long newLimitMinor) {
        if (status == CardStatus.BLOCKED || status == CardStatus.REPLACED) {
            throw new CardStateException("Cannot change limit on a " + status + " card");
        }
        this.dailyLimitMinor = newLimitMinor;
    }

    public void changePin(String newPinHash) {
        if (status == CardStatus.BLOCKED || status == CardStatus.REPLACED) {
            throw new CardStateException("Cannot change PIN on a " + status + " card");
        }
        this.pinHash = newPinHash;
    }

    /** Reporting a card lost permanently blocks it; a new card must be issued separately. */
    public void reportLost() {
        if (status == CardStatus.REPLACED) {
            throw new CardStateException("Card has already been replaced");
        }
        this.status = CardStatus.BLOCKED;
    }

    public void markReplacedBy(Long newCardId) {
        this.status = CardStatus.REPLACED;
        this.replacedByCardId = newCardId;
    }

    private void requireStatus(CardStatus required, String action) {
        if (status != required) {
            throw new CardStateException(
                    "Cannot %s a card in status %s (expected %s)".formatted(action, status, required));
        }
    }

    public Long getId() {
        return id;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public String getCardNumberMask() {
        return cardNumberMask;
    }

    public CardType getCardType() {
        return cardType;
    }

    public CardStatus getStatus() {
        return status;
    }

    public String getPinHash() {
        return pinHash;
    }

    public long getDailyLimitMinor() {
        return dailyLimitMinor;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
