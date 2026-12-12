package com.joellopez.banking.transfers.domain.event;

import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import java.time.Instant;

public record AccountOpened(AccountId accountId, CustomerId owner, Currency currency, Instant occurredAt)
        implements DomainEvent {

    @Override
    public String aggregateId() {
        return accountId.toString();
    }

    @Override
    public String type() {
        return "AccountOpened";
    }
}
