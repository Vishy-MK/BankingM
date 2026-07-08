package com.bankingm.card.api;

import com.bankingm.card.api.CardDtos.*;
import com.bankingm.card.domain.Card;
import com.bankingm.card.repository.CardRepository;
import com.bankingm.card.service.CardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/cards")
public class CardController {

    private final CardService cardService;
    private final CardRepository cardRepository;

    public CardController(CardService cardService, CardRepository cardRepository) {
        this.cardService = cardService;
        this.cardRepository = cardRepository;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CardView issue(@Valid @RequestBody IssueCardRequest request) {
        return cardService.issue(request);
    }

    @GetMapping("/account/{accountNumber}")
    public List<CardView> forAccount(@PathVariable String accountNumber) {
        return cardRepository.findByAccountNumber(accountNumber).stream().map(this::toView).toList();
    }

    @PostMapping("/{id}/freeze")
    public void freeze(@PathVariable Long id) {
        cardService.freeze(id);
    }

    @PostMapping("/{id}/unfreeze")
    public void unfreeze(@PathVariable Long id) {
        cardService.unfreeze(id);
    }

    @PutMapping("/{id}/daily-limit")
    public void setDailyLimit(@PathVariable Long id, @Valid @RequestBody SetDailyLimitRequest request) {
        cardService.setDailyLimit(id, request.dailyLimitMinor());
    }

    @PostMapping("/{id}/change-pin")
    public void changePin(@PathVariable Long id, @Valid @RequestBody ChangePinRequest request) {
        cardService.changePin(id, request.oldPin(), request.newPin());
    }

    @PostMapping("/{id}/report-lost")
    public CardView reportLostAndReplace(@PathVariable Long id, @RequestParam String newPin) {
        return cardService.reportLostAndReplace(id, newPin);
    }

    private CardView toView(Card card) {
        return new CardView(card.getId(), card.getAccountNumber(), card.getCardNumberMask(),
                card.getCardType(), card.getStatus(), card.getDailyLimitMinor());
    }
}
