package com.joellopez.banking.transfers.domain.model;

import java.time.Instant;
import java.util.Objects;

/** Transferencia ya ejecutada. Es inmutable: una transferencia no se edita, se revierte con otra. */
public record Transfer(
        TransferId id,
        AccountId source,
        AccountId target,
        Money amount,
        CustomerId requestedBy,
        String idempotencyKey,
        String description,
        Instant executedAt) {

    public Transfer {
        Objects.requireNonNull(id);
        Objects.requireNonNull(source);
        Objects.requireNonNull(target);
        Objects.requireNonNull(amount);
        Objects.requireNonNull(requestedBy);
        Objects.requireNonNull(idempotencyKey);
        Objects.requireNonNull(executedAt);
    }

    /** Indica si otra solicitud con la misma clave de idempotencia pide exactamente lo mismo. */
    public boolean sameRequestAs(AccountId otherSource, AccountId otherTarget, Money otherAmount) {
        return source.equals(otherSource) && target.equals(otherTarget) && amount.equals(otherAmount);
    }
}
