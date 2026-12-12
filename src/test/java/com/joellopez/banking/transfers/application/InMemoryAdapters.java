package com.joellopez.banking.transfers.application;

import com.joellopez.banking.transfers.application.port.out.AccountRepository;
import com.joellopez.banking.transfers.application.port.out.OutboxPort;
import com.joellopez.banking.transfers.application.port.out.TransferRepository;
import com.joellopez.banking.transfers.domain.event.DomainEvent;
import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import com.joellopez.banking.transfers.domain.model.Transfer;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Adaptadores en memoria: permiten probar los casos de uso sin base de datos ni Kafka. */
final class InMemoryAdapters implements AccountRepository, TransferRepository, OutboxPort {

    final Map<AccountId, Account> accounts = new HashMap<>();
    final List<Transfer> transfers = new ArrayList<>();
    final List<DomainEvent> events = new ArrayList<>();

    @Override
    public Optional<Account> findByIdForUpdate(AccountId id) {
        return Optional.ofNullable(accounts.get(id));
    }

    @Override
    public void save(Account account) {
        accounts.put(account.id(), account);
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(CustomerId requestedBy, String idempotencyKey) {
        return transfers.stream()
                .filter(t -> t.requestedBy().equals(requestedBy) && t.idempotencyKey().equals(idempotencyKey))
                .findFirst();
    }

    @Override
    public Money sumSentSince(AccountId source, Currency currency, Instant since) {
        return transfers.stream()
                .filter(t -> t.source().equals(source) && !t.executedAt().isBefore(since))
                .map(Transfer::amount)
                .reduce(Money.zero(currency), Money::add);
    }

    @Override
    public void save(Transfer transfer) {
        transfers.add(transfer);
    }

    @Override
    public void enqueue(DomainEvent event) {
        events.add(event);
    }
}
