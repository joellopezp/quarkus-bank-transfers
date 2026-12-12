package com.joellopez.banking.transfers.domain.event;

import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.TransferId;
import java.math.BigDecimal;
import java.time.Instant;

public record TransferCompleted(
        TransferId transferId,
        AccountId source,
        AccountId target,
        BigDecimal amount,
        Currency currency,
        Instant occurredAt) implements DomainEvent {

    @Override
    public String aggregateId() {
        return transferId.toString();
    }

    @Override
    public String type() {
        return "TransferCompleted";
    }
}
