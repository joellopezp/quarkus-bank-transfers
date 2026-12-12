package com.joellopez.banking.transfers.domain.exception;

import com.joellopez.banking.transfers.domain.model.AccountId;

public class AccountNotFoundException extends DomainException {

    public AccountNotFoundException(AccountId account) {
        super("ACCOUNT_NOT_FOUND", "No existe la cuenta " + account);
    }
}
