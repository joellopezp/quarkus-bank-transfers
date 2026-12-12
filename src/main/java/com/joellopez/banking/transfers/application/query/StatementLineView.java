package com.joellopez.banking.transfers.application.query;

import java.math.BigDecimal;
import java.time.Instant;

/** @param direction DEBIT si el dinero salió de la cuenta consultada, CREDIT si entró. */
public record StatementLineView(
        String transferId,
        String direction,
        String counterpartAccountId,
        BigDecimal amount,
        String currency,
        String description,
        Instant executedAt) {
}
