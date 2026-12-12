package com.joellopez.banking.transfers.domain.exception;

import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Money;

public class DailyLimitExceededException extends DomainException {

    public DailyLimitExceededException(AccountId account, Money limit, Money alreadySent, Money requested) {
        super("DAILY_LIMIT_EXCEEDED",
                "La cuenta " + account + " ya transfirió " + alreadySent + " hoy; con " + requested
                        + " superaría su límite diario de " + limit);
    }
}
