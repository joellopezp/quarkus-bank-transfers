package com.joellopez.banking.transfers.infrastructure.persistence;

import com.joellopez.banking.transfers.application.port.out.AccountRepository;
import com.joellopez.banking.transfers.domain.model.Account;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.domain.model.AccountStatus;
import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.CustomerId;
import com.joellopez.banking.transfers.domain.model.Money;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import java.time.Clock;
import java.util.Optional;

/** Adaptador de salida: traduce entre el agregado de dominio y la tabla accounts. */
@ApplicationScoped
public class JpaAccountRepository implements AccountRepository {

    private final EntityManager em;
    private final Clock clock;

    public JpaAccountRepository(EntityManager em, Clock clock) {
        this.em = em;
        this.clock = clock;
    }

    @Override
    public Optional<Account> findByIdForUpdate(AccountId id) {
        AccountEntity entity = em.find(AccountEntity.class, id.value(), LockModeType.PESSIMISTIC_WRITE);
        return Optional.ofNullable(entity).map(JpaAccountRepository::toDomain);
    }

    @Override
    public void save(Account account) {
        AccountEntity entity = em.find(AccountEntity.class, account.id().value());
        if (entity == null) {
            entity = new AccountEntity();
            entity.id = account.id().value();
            entity.ownerId = account.owner().value();
            entity.currency = account.currency().name();
            entity.createdAt = clock.instant();
            em.persist(entity);
        }
        entity.balance = account.balance().amount();
        entity.dailyLimit = account.dailyTransferLimit().amount();
        entity.status = account.status().name();
    }

    static Account toDomain(AccountEntity e) {
        Currency currency = Currency.valueOf(e.currency);
        return Account.reconstitute(new AccountId(e.id), new CustomerId(e.ownerId), currency,
                Money.of(e.balance, currency), Money.of(e.dailyLimit, currency), AccountStatus.valueOf(e.status));
    }
}
