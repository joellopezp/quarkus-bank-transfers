package com.joellopez.banking.transfers.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.joellopez.banking.transfers.domain.exception.AccountBlockedException;
import com.joellopez.banking.transfers.domain.exception.CurrencyMismatchException;
import com.joellopez.banking.transfers.domain.exception.DailyLimitExceededException;
import com.joellopez.banking.transfers.domain.exception.InsufficientFundsException;
import com.joellopez.banking.transfers.domain.exception.InvalidAmountException;
import com.joellopez.banking.transfers.domain.exception.SameAccountTransferException;
import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import com.joellopez.banking.transfers.domain.model.TransferService;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class TransferServiceTest {

    private static final CustomerId ALICE = new CustomerId("alice");
    private static final CustomerId BOB = new CustomerId("bob");
    private static final Instant NOW = Instant.parse("2026-12-12T15:00:00Z");

    private final TransferService service = new TransferService();

    private static Account account(CustomerId owner, String balance, String limit) {
        return Account.open(owner, Currency.PEN, Money.of(balance, Currency.PEN), Money.of(limit, Currency.PEN));
    }

    private static Money pen(String amount) {
        return Money.of(amount, Currency.PEN);
    }

    @Test
    void moves_money_between_accounts_and_emits_event() {
        Account source = account(ALICE, "1000", "5000");
        Account target = account(BOB, "50", "5000");

        TransferService.Outcome outcome = service.transfer(source, target, pen("250.50"), pen("0"),
                ALICE, "key-1", "Alquiler", NOW);

        assertEquals(pen("749.50"), source.balance());
        assertEquals(pen("300.50"), target.balance());
        assertEquals(source.id(), outcome.event().source());
        assertEquals(0, outcome.event().amount().compareTo(new java.math.BigDecimal("250.50")));
    }

    @Test
    void rejects_insufficient_funds_without_changing_balances() {
        Account source = account(ALICE, "100", "5000");
        Account target = account(BOB, "0", "5000");

        assertThrows(InsufficientFundsException.class,
                () -> service.transfer(source, target, pen("100.01"), pen("0"), ALICE, "k", null, NOW));
        assertEquals(pen("100"), source.balance());
        assertEquals(pen("0"), target.balance());
    }

    @Test
    void rejects_transfer_over_daily_limit() {
        Account source = account(ALICE, "10000", "1000");
        Account target = account(BOB, "0", "5000");

        assertThrows(DailyLimitExceededException.class,
                () -> service.transfer(source, target, pen("300"), pen("800"), ALICE, "k", null, NOW));
    }

    @Test
    void allows_transfer_exactly_at_daily_limit() {
        Account source = account(ALICE, "10000", "1000");
        Account target = account(BOB, "0", "5000");

        service.transfer(source, target, pen("200"), pen("800"), ALICE, "k", null, NOW);

        assertEquals(pen("9800"), source.balance());
    }

    @Test
    void rejects_same_account_zero_amount_and_other_currency() {
        Account source = account(ALICE, "100", "5000");
        Account usd = Account.open(BOB, Currency.USD, Money.of("0", Currency.USD), Money.of("100", Currency.USD));

        assertThrows(SameAccountTransferException.class,
                () -> service.transfer(source, source, pen("1"), pen("0"), ALICE, "k", null, NOW));
        assertThrows(InvalidAmountException.class,
                () -> service.transfer(source, account(BOB, "0", "10"), pen("0"), pen("0"), ALICE, "k", null, NOW));
        assertThrows(CurrencyMismatchException.class,
                () -> service.transfer(source, usd, pen("1"), pen("0"), ALICE, "k", null, NOW));
    }

    @Test
    void blocked_accounts_cannot_send_or_receive() {
        Account source = account(ALICE, "100", "5000");
        Account target = account(BOB, "0", "5000");
        target.block();

        assertThrows(AccountBlockedException.class,
                () -> service.transfer(source, target, pen("1"), pen("0"), ALICE, "k", null, NOW));
        assertEquals(pen("100"), source.balance());
    }
}
