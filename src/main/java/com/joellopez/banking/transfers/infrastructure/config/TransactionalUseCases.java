package com.joellopez.banking.transfers.infrastructure.config;

import com.joellopez.banking.transfers.application.Requester;
import com.joellopez.banking.transfers.application.command.OpenAccountCommand;
import com.joellopez.banking.transfers.application.command.OpenAccountHandler;
import com.joellopez.banking.transfers.application.command.TransferMoneyCommand;
import com.joellopez.banking.transfers.application.command.TransferMoneyHandler;
import com.joellopez.banking.transfers.application.command.TransferResult;
import com.joellopez.banking.transfers.application.port.in.AccountQueries;
import com.joellopez.banking.transfers.application.port.in.OpenAccountUseCase;
import com.joellopez.banking.transfers.application.port.in.TransferMoneyUseCase;
import com.joellopez.banking.transfers.application.query.AccountBalanceView;
import com.joellopez.banking.transfers.application.query.AccountQueryHandler;
import com.joellopez.banking.transfers.application.query.StatementLineView;
import com.joellopez.banking.transfers.domain.exception.DomainException;
import com.joellopez.banking.transfers.domain.model.AccountId;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;
import java.util.List;

/**
 * Límite transaccional y métricas alrededor de los casos de uso.
 * Comandos: una transacción de escritura. Consultas: transacción solo para lectura.
 */
@ApplicationScoped
public class TransactionalUseCases implements TransferMoneyUseCase, OpenAccountUseCase, AccountQueries {

    private final TransferMoneyHandler transferMoney;
    private final OpenAccountHandler openAccount;
    private final AccountQueryHandler queries;
    private final MeterRegistry registry;

    public TransactionalUseCases(TransferMoneyHandler transferMoney, OpenAccountHandler openAccount,
                                 AccountQueryHandler queries, MeterRegistry registry) {
        this.transferMoney = transferMoney;
        this.openAccount = openAccount;
        this.queries = queries;
        this.registry = registry;
    }

    @Override
    @Transactional
    public TransferResult handle(TransferMoneyCommand command) {
        Timer.Sample sample = Timer.start(registry);
        String outcome = "completed";
        String reason = "none";
        try {
            TransferResult result = transferMoney.handle(command);
            if (result.replayed()) {
                outcome = "replayed";
            }
            return result;
        } catch (DomainException e) {
            outcome = "rejected";
            reason = e.code();
            throw e;
        } catch (RuntimeException e) {
            outcome = "error";
            throw e;
        } finally {
            sample.stop(Timer.builder("bank.transfers")
                    .description("Transferencias procesadas por resultado")
                    .tag("outcome", outcome)
                    .tag("reason", reason)
                    .register(registry));
        }
    }

    @Override
    @Transactional
    public AccountId handle(OpenAccountCommand command) {
        AccountId id = openAccount.handle(command);
        registry.counter("bank.accounts.opened", "currency", command.currency().name()).increment();
        return id;
    }

    @Override
    @Transactional(Transactional.TxType.SUPPORTS)
    public AccountBalanceView balance(Requester requester, AccountId account) {
        return queries.balance(requester, account);
    }

    @Override
    @Transactional(Transactional.TxType.SUPPORTS)
    public List<StatementLineView> statement(Requester requester, AccountId account, int limit) {
        return queries.statement(requester, account, limit);
    }

    @Override
    @Transactional(Transactional.TxType.SUPPORTS)
    public List<AccountBalanceView> myAccounts(Requester requester) {
        return queries.myAccounts(requester);
    }
}
