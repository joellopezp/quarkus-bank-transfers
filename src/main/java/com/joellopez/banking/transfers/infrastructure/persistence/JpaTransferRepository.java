package com.joellopez.banking.transfers.infrastructure.persistence;

import com.joellopez.banking.transfers.application.port.out.TransferRepository;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import com.joellopez.banking.transfers.domain.model.Transfer;
import com.joellopez.banking.transfers.domain.model.TransferId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

@ApplicationScoped
public class JpaTransferRepository implements TransferRepository {

    private final EntityManager em;

    public JpaTransferRepository(EntityManager em) {
        this.em = em;
    }

    @Override
    public Optional<Transfer> findByIdempotencyKey(CustomerId requestedBy, String idempotencyKey) {
        return em.createQuery("""
                        select t from TransferEntity t
                        where t.requestedBy = :requestedBy and t.idempotencyKey = :key""", TransferEntity.class)
                .setParameter("requestedBy", requestedBy.value())
                .setParameter("key", idempotencyKey)
                .getResultStream()
                .findFirst()
                .map(JpaTransferRepository::toDomain);
    }

    @Override
    public Money sumSentSince(AccountId source, Currency currency, Instant since) {
        BigDecimal total = em.createQuery("""
                        select coalesce(sum(t.amount), 0) from TransferEntity t
                        where t.sourceAccountId = :source and t.executedAt >= :since""", BigDecimal.class)
                .setParameter("source", source.value())
                .setParameter("since", since)
                .getSingleResult();
        return Money.of(total.setScale(2), currency);
    }

    @Override
    public void save(Transfer transfer) {
        TransferEntity e = new TransferEntity();
        e.id = transfer.id().value();
        e.sourceAccountId = transfer.source().value();
        e.targetAccountId = transfer.target().value();
        e.amount = transfer.amount().amount();
        e.currency = transfer.amount().currency().name();
        e.requestedBy = transfer.requestedBy().value();
        e.idempotencyKey = transfer.idempotencyKey();
        e.description = transfer.description();
        e.executedAt = transfer.executedAt();
        em.persist(e);
        // Forzamos el INSERT ahora: si dos solicitudes simultáneas usan la misma clave,
        // la restricción única falla aquí y se responde 409 en lugar de un error al hacer commit.
        em.flush();
    }

    static Transfer toDomain(TransferEntity e) {
        Currency currency = Currency.valueOf(e.currency);
        return new Transfer(new TransferId(e.id), new AccountId(e.sourceAccountId), new AccountId(e.targetAccountId),
                Money.of(e.amount, currency), new CustomerId(e.requestedBy), e.idempotencyKey, e.description,
                e.executedAt);
    }
}
