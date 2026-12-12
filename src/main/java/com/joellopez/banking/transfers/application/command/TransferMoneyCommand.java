package com.joellopez.banking.transfers.application.command;

import com.joellopez.banking.transfers.application.Requester;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import java.math.BigDecimal;

public record TransferMoneyCommand(
        Requester requester,
        String idempotencyKey,
        AccountId source,
        AccountId target,
        BigDecimal amount,
        Currency currency,
        String description) {
}
