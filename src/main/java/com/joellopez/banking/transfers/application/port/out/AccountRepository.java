package com.joellopez.banking.transfers.application.port.out;

import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.AccountId;
import java.util.Optional;

/** Puerto de escritura de cuentas (lado de comandos). */
public interface AccountRepository {

    /** Carga la cuenta bloqueando su fila hasta el fin de la transacción. */
    Optional<Account> findByIdForUpdate(AccountId id);

    void save(Account account);
}
