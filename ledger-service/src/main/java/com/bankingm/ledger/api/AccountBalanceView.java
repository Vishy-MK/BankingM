package com.bankingm.ledger.api;

import java.io.Serializable;

public record AccountBalanceView(String accountNumber, String currency, long balanceMinor) implements Serializable {
}
