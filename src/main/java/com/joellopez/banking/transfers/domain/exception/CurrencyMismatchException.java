package com.joellopez.banking.transfers.domain.exception;

import com.joellopez.banking.transfers.domain.model.Currency;

public class CurrencyMismatchException extends DomainException {

    public CurrencyMismatchException(Currency expected, Currency actual) {
        super("CURRENCY_MISMATCH", "Se esperaba " + expected + " y se recibió " + actual);
    }
}
