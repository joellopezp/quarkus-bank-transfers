package com.joellopez.banking.transfers.application.port.out;

import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import com.joellopez.banking.transfers.domain.model.Transfer;
import java.time.Instant;
import java.util.Optional;

public interface TransferRepository {

    Optional<Transfer> findByIdempotencyKey(CustomerId requestedBy, String idempotencyKey);

    /** Suma de lo transferido desde la cuenta a partir del instante dado (para el límite diario). */
    Money sumSentSince(AccountId source, Currency currency, Instant since);

    void save(Transfer transfer);
}
