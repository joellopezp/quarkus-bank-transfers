package com.joellopez.banking.transfers.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.joellopez.banking.transfers.application.port.out.AccountReadModel;
import com.joellopez.banking.transfers.application.query.AccountBalanceView;
import com.joellopez.banking.transfers.application.query.AccountQueryHandler;
import com.joellopez.banking.transfers.application.query.StatementLineView;
import com.joellopez.banking.transfers.domain.exception.AccessDeniedException;
import com.joellopez.banking.transfers.domain.exception.AccountNotFoundException;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AccountQueryHandlerTest {

    private static final AccountId ALICE_ACCOUNT = AccountId.newId();

    private int lastLimit;

    private final AccountReadModel readModel = new AccountReadModel() {
        @Override
        public Optional<CustomerId> ownerOf(AccountId account) {
            return account.equals(ALICE_ACCOUNT) ? Optional.of(new CustomerId("alice")) : Optional.empty();
        }

        @Override
        public Optional<AccountBalanceView> balance(AccountId account) {
            return Optional.of(new AccountBalanceView(account.toString(), "alice", "PEN",
                    new BigDecimal("10.00"), new BigDecimal("5000.00"), "ACTIVE"));
        }

        @Override
        public List<StatementLineView> statement(AccountId account, int limit) {
            lastLimit = limit;
            return List.of();
        }

        @Override
        public List<AccountBalanceView> accountsOf(CustomerId owner) {
            return List.of();
        }
    };

    private final AccountQueryHandler handler = new AccountQueryHandler(readModel);

    @Test
    void owner_and_operator_can_read_balance() {
        assertEquals("alice", handler.balance(Requester.customer("alice"), ALICE_ACCOUNT).ownerId());
        assertEquals("alice", handler.balance(Requester.operator("olivia"), ALICE_ACCOUNT).ownerId());
    }

    @Test
    void other_customer_cannot_read_balance() {
        assertThrows(AccessDeniedException.class, () -> handler.balance(Requester.customer("bob"), ALICE_ACCOUNT));
    }

    @Test
    void unknown_account_is_reported() {
        assertThrows(AccountNotFoundException.class,
                () -> handler.balance(Requester.operator("olivia"), AccountId.newId()));
    }

    @Test
    void statement_limit_is_capped() {
        handler.statement(Requester.customer("alice"), ALICE_ACCOUNT, 10_000);
        assertEquals(200, lastLimit);
    }
}
