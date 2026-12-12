package com.joellopez.banking.transfers.domain.model;

import com.joellopez.banking.transfers.domain.event.TransferCompleted;
import com.joellopez.banking.transfers.domain.exception.CurrencyMismatchException;
import com.joellopez.banking.transfers.domain.exception.DailyLimitExceededException;
import com.joellopez.banking.transfers.domain.exception.InvalidAmountException;
import com.joellopez.banking.transfers.domain.exception.SameAccountTransferException;
import java.time.Instant;

/**
 * Servicio de dominio: una transferencia involucra dos agregados, así que la regla
 * no pertenece a ninguno de los dos por separado. Es una clase pura, sin framework.
 */
public final class TransferService {

    public record Outcome(Transfer transfer, TransferCompleted event) {
    }

    public Outcome transfer(Account source, Account target, Money amount, Money alreadySentToday,
                            CustomerId requestedBy, String idempotencyKey, String description, Instant now) {
        if (source.id().equals(target.id())) {
            throw new SameAccountTransferException(source.id());
        }
        if (!amount.isPositive()) {
            throw new InvalidAmountException("El importe de la transferencia debe ser mayor que cero");
        }
        if (amount.currency() != source.currency()) {
            throw new CurrencyMismatchException(source.currency(), amount.currency());
        }
        if (target.currency() != source.currency()) {
            throw new CurrencyMismatchException(source.currency(), target.currency());
        }
        source.ensureActive();
        target.ensureActive();

        Money afterThisTransfer = alreadySentToday.add(amount);
        if (afterThisTransfer.isGreaterThan(source.dailyTransferLimit())) {
            throw new DailyLimitExceededException(source.id(), source.dailyTransferLimit(), alreadySentToday, amount);
        }

        source.debit(amount);
        target.credit(amount);

        Transfer transfer = new Transfer(TransferId.newId(), source.id(), target.id(), amount,
                requestedBy, idempotencyKey, description, now);
        TransferCompleted event = new TransferCompleted(transfer.id(), source.id(), target.id(),
                amount.amount(), amount.currency(), now);
        return new Outcome(transfer, event);
    }
}
