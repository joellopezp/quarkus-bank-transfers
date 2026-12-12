package com.joellopez.banking.transfers.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.joellopez.banking.transfers.application.command.TransferMoneyCommand;
import com.joellopez.banking.transfers.application.command.TransferMoneyHandler;
import com.joellopez.banking.transfers.application.command.TransferResult;
import com.joellopez.banking.transfers.domain.event.TransferCompleted;
import com.joellopez.banking.transfers.domain.exception.AccessDeniedException;
import com.joellopez.banking.transfers.domain.exception.AccountNotFoundException;
import com.joellopez.banking.transfers.domain.exception.DailyLimitExceededException;
import com.joellopez.banking.transfers.domain.exception.IdempotencyConflictException;
import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import com.joellopez.banking.transfers.domain.model.TransferService;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class TransferMoneyHandlerTest {

    private static final ZoneId LIMA = ZoneId.of("America/Lima");

    private final InMemoryAdapters store = new InMemoryAdapters();
    private final MutableClock clock = new MutableClock(Instant.parse("2026-12-12T15:00:00Z"));
    private final TransferMoneyHandler handler =
            new TransferMoneyHandler(store, store, store, new TransferService(), clock, LIMA);

    private final Account alice = Account.open(new CustomerId("alice"), Currency.PEN,
            Money.of("2000", Currency.PEN), Money.of("1000", Currency.PEN));
    private final Account bob = Account.open(new CustomerId("bob"), Currency.PEN,
            Money.of("0", Currency.PEN), Money.of("1000", Currency.PEN));

    TransferMoneyHandlerTest() {
        store.save(alice);
        store.save(bob);
    }

    private TransferMoneyCommand command(String requester, String key, AccountId from, AccountId to, String amount) {
        return new TransferMoneyCommand(Requester.customer(requester), key, from, to,
                new BigDecimal(amount), Currency.PEN, "Pago");
    }

    @Test
    void transfers_and_publishes_event_to_outbox() {
        TransferResult result = handler.handle(command("alice", "k1", alice.id(), bob.id(), "300"));

        assertFalse(result.replayed());
        assertEquals(Money.of("1700", Currency.PEN), store.accounts.get(alice.id()).balance());
        assertEquals(Money.of("300", Currency.PEN), store.accounts.get(bob.id()).balance());
        assertEquals(1, store.transfers.size());
        assertTrue(store.events.get(0) instanceof TransferCompleted);
    }

    @Test
    void same_idempotency_key_returns_original_transfer_without_moving_money_twice() {
        TransferResult first = handler.handle(command("alice", "k1", alice.id(), bob.id(), "300"));
        TransferResult retry = handler.handle(command("alice", "k1", alice.id(), bob.id(), "300"));

        assertTrue(retry.replayed());
        assertEquals(first.transfer().id(), retry.transfer().id());
        assertEquals(Money.of("1700", Currency.PEN), store.accounts.get(alice.id()).balance());
        assertEquals(1, store.events.size());
    }

    @Test
    void reused_idempotency_key_with_different_data_is_rejected() {
        handler.handle(command("alice", "k1", alice.id(), bob.id(), "300"));

        assertThrows(IdempotencyConflictException.class,
                () -> handler.handle(command("alice", "k1", alice.id(), bob.id(), "301")));
    }

    @Test
    void only_the_owner_can_transfer_from_an_account() {
        assertThrows(AccessDeniedException.class,
                () -> handler.handle(command("bob", "k1", alice.id(), bob.id(), "10")));
        assertEquals(Money.of("2000", Currency.PEN), store.accounts.get(alice.id()).balance());
    }

    @Test
    void unknown_account_is_reported() {
        assertThrows(AccountNotFoundException.class,
                () -> handler.handle(command("alice", "k1", alice.id(), AccountId.newId(), "10")));
    }

    @Test
    void daily_limit_resets_at_midnight_in_lima() {
        handler.handle(command("alice", "k1", alice.id(), bob.id(), "900"));
        assertThrows(DailyLimitExceededException.class,
                () -> handler.handle(command("alice", "k2", alice.id(), bob.id(), "200")));

        // 15:00 UTC = 10:00 en Lima. Avanzamos 15 horas: ya es el día siguiente en Lima.
        clock.advanceHours(15);
        handler.handle(command("alice", "k3", alice.id(), bob.id(), "200"));
        assertEquals(Money.of("900", Currency.PEN), store.accounts.get(alice.id()).balance());
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advanceHours(long hours) {
            now = now.plusSeconds(hours * 3600);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
