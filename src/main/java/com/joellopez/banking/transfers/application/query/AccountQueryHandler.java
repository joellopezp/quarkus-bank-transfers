package com.joellopez.banking.transfers.application.query;

import com.joellopez.banking.transfers.application.Requester;
import com.joellopez.banking.transfers.application.port.in.AccountQueries;
import com.joellopez.banking.transfers.application.port.out.AccountReadModel;
import com.joellopez.banking.transfers.domain.exception.AccessDeniedException;
import com.joellopez.banking.transfers.domain.exception.AccountNotFoundException;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import java.util.List;

/** Lado de consultas de CQRS: lee vistas, nunca modifica estado. */
public final class AccountQueryHandler implements AccountQueries {

    private static final int MAX_STATEMENT_LINES = 200;

    private final AccountReadModel readModel;

    public AccountQueryHandler(AccountReadModel readModel) {
        this.readModel = readModel;
    }

    @Override
    public AccountBalanceView balance(Requester requester, AccountId account) {
        authorize(requester, account);
        return readModel.balance(account).orElseThrow(() -> new AccountNotFoundException(account));
    }

    @Override
    public List<StatementLineView> statement(Requester requester, AccountId account, int limit) {
        authorize(requester, account);
        int safeLimit = Math.max(1, Math.min(limit, MAX_STATEMENT_LINES));
        return readModel.statement(account, safeLimit);
    }

    @Override
    public List<AccountBalanceView> myAccounts(Requester requester) {
        return readModel.accountsOf(requester.id());
    }

    private void authorize(Requester requester, AccountId account) {
        CustomerId owner = readModel.ownerOf(account).orElseThrow(() -> new AccountNotFoundException(account));
        if (!requester.operator() && !owner.equals(requester.id())) {
            throw new AccessDeniedException("La cuenta " + account + " no pertenece al usuario autenticado");
        }
    }
}
