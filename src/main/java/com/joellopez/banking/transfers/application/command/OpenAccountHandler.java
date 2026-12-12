package com.joellopez.banking.transfers.application.command;

import com.joellopez.banking.transfers.application.port.in.OpenAccountUseCase;
import com.joellopez.banking.transfers.application.port.out.AccountRepository;
import com.joellopez.banking.transfers.application.port.out.OutboxPort;
import com.joellopez.banking.transfers.domain.exception.AccessDeniedException;
import com.joellopez.banking.transfers.domain.event.AccountOpened;
import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import java.math.BigDecimal;
import java.time.Clock;

public final class OpenAccountHandler implements OpenAccountUseCase {

    private final AccountRepository accounts;
    private final OutboxPort outbox;
    private final Clock clock;
    private final BigDecimal defaultDailyLimit;

    public OpenAccountHandler(AccountRepository accounts, OutboxPort outbox, Clock clock, BigDecimal defaultDailyLimit) {
        this.accounts = accounts;
        this.outbox = outbox;
        this.clock = clock;
        this.defaultDailyLimit = defaultDailyLimit;
    }

    @Override
    public AccountId handle(OpenAccountCommand command) {
        CustomerId owner = command.requester().operator() && command.ownerId() != null && !command.ownerId().isBlank()
                ? new CustomerId(command.ownerId())
                : command.requester().id();
        BigDecimal deposit = command.initialDeposit() == null ? BigDecimal.ZERO : command.initialDeposit();
        if (!command.requester().operator() && deposit.signum() != 0) {
            // Un cliente abre su cuenta en cero; el abono inicial lo registra un operador (p. ej. en agencia).
            throw new AccessDeniedException("Solo un operador puede registrar un depósito inicial");
        }

        Account account = Account.open(owner, command.currency(),
                Money.of(deposit, command.currency()),
                Money.of(defaultDailyLimit, command.currency()));

        accounts.save(account);
        outbox.enqueue(new AccountOpened(account.id(), owner, account.currency(), clock.instant()));
        return account.id();
    }
}
