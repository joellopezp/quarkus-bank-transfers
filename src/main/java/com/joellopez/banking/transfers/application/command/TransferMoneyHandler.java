package com.joellopez.banking.transfers.application.command;

import com.joellopez.banking.transfers.application.port.in.TransferMoneyUseCase;
import com.joellopez.banking.transfers.application.port.out.AccountRepository;
import com.joellopez.banking.transfers.application.port.out.OutboxPort;
import com.joellopez.banking.transfers.application.port.out.TransferRepository;
import com.joellopez.banking.transfers.domain.exception.AccessDeniedException;
import com.joellopez.banking.transfers.domain.exception.AccountNotFoundException;
import com.joellopez.banking.transfers.domain.exception.IdempotencyConflictException;
import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Money;
import com.joellopez.banking.transfers.domain.model.Transfer;
import com.joellopez.banking.transfers.domain.model.TransferService;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

/**
 * Caso de uso "transferir dinero". Debe ejecutarse dentro de una transacción
 * (la abre el adaptador de infraestructura).
 */
public final class TransferMoneyHandler implements TransferMoneyUseCase {

    private final AccountRepository accounts;
    private final TransferRepository transfers;
    private final OutboxPort outbox;
    private final TransferService transferService;
    private final Clock clock;
    private final ZoneId businessZone;

    public TransferMoneyHandler(AccountRepository accounts, TransferRepository transfers, OutboxPort outbox,
                                TransferService transferService, Clock clock, ZoneId businessZone) {
        this.accounts = accounts;
        this.transfers = transfers;
        this.outbox = outbox;
        this.transferService = transferService;
        this.clock = clock;
        this.businessZone = businessZone;
    }

    @Override
    public TransferResult handle(TransferMoneyCommand command) {
        Money amount = Money.of(command.amount(), command.currency());

        // 1. Idempotencia: si el cliente reintenta la misma solicitud, devolvemos la transferencia original.
        Optional<Transfer> previous = transfers.findByIdempotencyKey(command.requester().id(), command.idempotencyKey());
        if (previous.isPresent()) {
            if (!previous.get().sameRequestAs(command.source(), command.target(), amount)) {
                throw new IdempotencyConflictException(command.idempotencyKey());
            }
            return new TransferResult(previous.get(), true);
        }

        // 2. Bloqueo de ambas cuentas siempre en el mismo orden, para evitar deadlocks entre transferencias cruzadas.
        Account source;
        Account target;
        if (command.source().compareTo(command.target()) <= 0) {
            source = load(command.source());
            target = load(command.target());
        } else {
            target = load(command.target());
            source = load(command.source());
        }

        // 3. Solo el titular puede mover dinero de su cuenta.
        if (!source.isOwnedBy(command.requester().id())) {
            throw new AccessDeniedException("Solo el titular puede transferir desde la cuenta " + source.id());
        }

        // 4. Reglas de negocio en el dominio.
        Instant now = clock.instant();
        Instant startOfDay = LocalDate.ofInstant(now, businessZone).atStartOfDay(businessZone).toInstant();
        Money sentToday = transfers.sumSentSince(source.id(), source.currency(), startOfDay);

        TransferService.Outcome outcome = transferService.transfer(source, target, amount, sentToday,
                command.requester().id(), command.idempotencyKey(), command.description(), now);

        // 5. Persistencia y evento en la misma transacción.
        accounts.save(source);
        accounts.save(target);
        transfers.save(outcome.transfer());
        outbox.enqueue(outcome.event());

        return new TransferResult(outcome.transfer(), false);
    }

    private Account load(AccountId id) {
        return accounts.findByIdForUpdate(id).orElseThrow(() -> new AccountNotFoundException(id));
    }
}
