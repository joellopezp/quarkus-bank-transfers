package com.joellopez.banking.transfers.infrastructure.persistence;

import com.joellopez.banking.transfers.application.port.out.AccountReadModel;
import com.joellopez.banking.transfers.application.query.AccountBalanceView;
import com.joellopez.banking.transfers.application.query.StatementLineView;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.List;
import java.util.Optional;

/**
 * Lado de lectura de CQRS: proyecta directamente a vistas con consultas JPQL,
 * sin reconstruir agregados ni bloquear filas.
 */
@ApplicationScoped
public class JpaAccountReadModel implements AccountReadModel {

    private final EntityManager em;

    public JpaAccountReadModel(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<CustomerId> ownerOf(AccountId account) {
        return em.createQuery("select a.ownerId from AccountEntity a where a.id = :id", String.class)
                .setParameter("id", account.value())
                .getResultStream()
                .findFirst()
                .map(CustomerId::new);
    }

    @Override
    public Optional<AccountBalanceView> balance(AccountId account) {
        return em.createQuery("""
                        select new com.joellopez.banking.transfers.application.query.AccountBalanceView(
                            cast(a.id as String), a.ownerId, a.currency, a.balance, a.dailyLimit, a.status)
                        from AccountEntity a where a.id = :id""", AccountBalanceView.class)
                .setParameter("id", account.value())
                .getResultStream()
                .findFirst();
    }

    @Override
    public List<AccountBalanceView> accountsOf(CustomerId owner) {
        return em.createQuery("""
                        select new com.joellopez.banking.transfers.application.query.AccountBalanceView(
                            cast(a.id as String), a.ownerId, a.currency, a.balance, a.dailyLimit, a.status)
                        from AccountEntity a where a.ownerId = :owner order by a.createdAt""", AccountBalanceView.class)
                .setParameter("owner", owner.value())
                .getResultList();
    }

    @Override
    public List<StatementLineView> statement(AccountId account, int limit) {
        List<TransferEntity> rows = em.createQuery("""
                        select t from TransferEntity t
                        where t.sourceAccountId = :id or t.targetAccountId = :id
                        order by t.executedAt desc""", TransferEntity.class)
                .setParameter("id", account.value())
                .setMaxResults(limit)
                .getResultList();
        return rows.stream().map(t -> {
            boolean debit = t.sourceAccountId.equals(account.value());
            return new StatementLineView(t.id.toString(), debit ? "DEBIT" : "CREDIT",
                    (debit ? t.targetAccountId : t.sourceAccountId).toString(),
                    t.amount, t.currency, t.description, t.executedAt);
        }).toList();
    }
}
