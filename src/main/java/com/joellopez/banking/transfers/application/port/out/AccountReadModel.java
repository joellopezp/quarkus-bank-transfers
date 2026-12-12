package com.joellopez.banking.transfers.application.port.out;

import com.joellopez.banking.transfers.application.query.AccountBalanceView;
import com.joellopez.banking.transfers.application.query.StatementLineView;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import java.util.List;
import java.util.Optional;

/** Puerto de lectura (lado de consultas de CQRS): devuelve vistas listas para mostrar, sin cargar agregados. */
public interface AccountReadModel {

    Optional<CustomerId> ownerOf(AccountId account);

    Optional<AccountBalanceView> balance(AccountId account);

    List<StatementLineView> statement(AccountId account, int limit);

    List<AccountBalanceView> accountsOf(CustomerId owner);
}
