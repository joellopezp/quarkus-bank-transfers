package com.joellopez.banking.transfers.application.query;

import java.math.BigDecimal;

public record AccountBalanceView(
        String accountId,
        String ownerId,
        String currency,
        BigDecimal balance,
        BigDecimal dailyTransferLimit,
        String status) {
}
