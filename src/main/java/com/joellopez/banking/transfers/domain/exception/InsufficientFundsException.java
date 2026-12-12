package com.joellopez.banking.transfers.domain.exception;

import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Money;

public class InsufficientFundsException extends DomainException {

    public InsufficientFundsException(AccountId account, Money balance, Money requested) {
        super("INSUFFICIENT_FUNDS",
                "La cuenta " + account + " tiene " + balance + " y se intentó transferir " + requested);
    }
}
