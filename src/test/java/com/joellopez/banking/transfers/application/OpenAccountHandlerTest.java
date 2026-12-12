package com.joellopez.banking.transfers.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.joellopez.banking.transfers.application.command.OpenAccountCommand;
import com.joellopez.banking.transfers.application.command.OpenAccountHandler;
import com.joellopez.banking.transfers.domain.event.AccountOpened;
import com.joellopez.banking.transfers.domain.exception.AccessDeniedException;
import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class OpenAccountHandlerTest {

    private final InMemoryAdapters store = new InMemoryAdapters();
    private final OpenAccountHandler handler = new OpenAccountHandler(store, store,
            Clock.fixed(Instant.parse("2026-12-12T15:00:00Z"), ZoneOffset.UTC), new BigDecimal("5000"));

    @Test
    void customer_opens_own_account_with_zero_balance() {
        AccountId id = handler.handle(new OpenAccountCommand(Requester.customer("alice"), "bob", Currency.PEN, null));

        Account account = store.accounts.get(id);
        assertEquals(new CustomerId("alice"), account.owner());
        assertEquals(Money.zero(Currency.PEN), account.balance());
        assertEquals(Money.of("5000", Currency.PEN), account.dailyTransferLimit());
        assertTrue(store.events.get(0) instanceof AccountOpened);
    }

    @Test
    void customer_cannot_set_initial_deposit() {
        assertThrows(AccessDeniedException.class, () -> handler.handle(
                new OpenAccountCommand(Requester.customer("alice"), null, Currency.PEN, new BigDecimal("100"))));
        assertTrue(store.accounts.isEmpty());
    }

    @Test
    void operator_opens_account_for_a_customer_with_deposit() {
        AccountId id = handler.handle(new OpenAccountCommand(Requester.operator("olivia"), "bob", Currency.USD,
                new BigDecimal("250.75")));

        Account account = store.accounts.get(id);
        assertEquals(new CustomerId("bob"), account.owner());
        assertEquals(Money.of("250.75", Currency.USD), account.balance());
    }
}
