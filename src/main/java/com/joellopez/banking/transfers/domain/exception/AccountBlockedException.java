package com.joellopez.banking.transfers.domain.exception;

import com.joellopez.banking.transfers.domain.model.AccountId;

public class AccountBlockedException extends DomainException {

    public AccountBlockedException(AccountId account) {
        super("ACCOUNT_BLOCKED", "La cuenta " + account + " está bloqueada");
    }
}
