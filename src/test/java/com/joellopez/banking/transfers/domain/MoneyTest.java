package com.joellopez.banking.transfers.domain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.joellopez.banking.transfers.domain.exception.CurrencyMismatchException;
import com.joellopez.banking.transfers.domain.exception.InvalidAmountException;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.Money;
import org.junit.jupiter.api.Test;

class MoneyTest {

    @Test
    void normalizes_to_two_decimals() {
        assertEquals("100.00", Money.of("100", Currency.PEN).amount().toPlainString());
        assertEquals(Money.of("10.5", Currency.PEN), Money.of("10.50", Currency.PEN));
    }

    @Test
    void rejects_more_than_two_decimals() {
        assertThrows(InvalidAmountException.class, () -> Money.of("10.001", Currency.PEN));
    }

    @Test
    void adds_and_subtracts_in_same_currency() {
        Money total = Money.of("10.10", Currency.PEN).add(Money.of("0.90", Currency.PEN));
        assertEquals(Money.of("11.00", Currency.PEN), total);
        assertEquals(Money.of("1.00", Currency.PEN), total.subtract(Money.of("10", Currency.PEN)));
    }

    @Test
    void never_mixes_currencies() {
        assertThrows(CurrencyMismatchException.class,
                () -> Money.of("1", Currency.PEN).add(Money.of("1", Currency.USD)));
    }

    @Test
    void compares_amounts() {
        assertTrue(Money.of("2", Currency.USD).isGreaterThan(Money.of("1.99", Currency.USD)));
    }
}
