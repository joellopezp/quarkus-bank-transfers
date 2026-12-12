package com.joellopez.banking.transfers.application.port.in;

import com.joellopez.banking.transfers.application.Requester;
import com.joellopez.banking.transfers.application.query.AccountBalanceView;
import com.joellopez.banking.transfers.application.query.StatementLineView;
import com.joellopez.banking.transfers.domain.model.AccountId;
import java.util.List;

public interface AccountQueries {

    AccountBalanceView balance(Requester requester, AccountId account);

    List<StatementLineView> statement(Requester requester, AccountId account, int limit);

    List<AccountBalanceView> myAccounts(Requester requester);
}
