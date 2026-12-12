package com.joellopez.banking.transfers.domain.exception;

import com.joellopez.banking.transfers.domain.model.AccountId;

public class SameAccountTransferException extends DomainException {

    public SameAccountTransferException(AccountId account) {
        super("SAME_ACCOUNT", "No se puede transferir de la cuenta " + account + " a sí misma");
    }
}
