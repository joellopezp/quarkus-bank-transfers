package com.joellopez.banking.transfers.domain.model;

import com.joellopez.banking.transfers.domain.exception.AccountBlockedException;
import com.joellopez.banking.transfers.domain.exception.InsufficientFundsException;
import com.joellopez.banking.transfers.domain.exception.InvalidAmountException;
import java.util.Objects;

/**
 * Agregado Cuenta. Protege sus invariantes: el saldo nunca queda negativo
 * y una cuenta bloqueada no puede enviar ni recibir dinero.
 */
public final class Account {

    private final AccountId id;
    private final CustomerId owner;
    private final Currency currency;
    private final Money dailyTransferLimit;
    private Money balance;
    private AccountStatus status;

    private Account(AccountId id, CustomerId owner, Currency currency, Money balance,
                    Money dailyTransferLimit, AccountStatus status) {
        this.id = Objects.requireNonNull(id);
        this.owner = Objects.requireNonNull(owner);
        this.currency = Objects.requireNonNull(currency);
        this.balance = Objects.requireNonNull(balance);
        this.dailyTransferLimit = Objects.requireNonNull(dailyTransferLimit);
        this.status = Objects.requireNonNull(status);
    }

    /** Abre una cuenta nueva con un depósito inicial (puede ser cero). */
    public static Account open(CustomerId owner, Currency currency, Money initialDeposit, Money dailyTransferLimit) {
        if (initialDeposit.currency() != currency || dailyTransferLimit.currency() != currency) {
            throw new InvalidAmountException("El depósito inicial y el límite diario deben estar en " + currency);
        }
        if (initialDeposit.isNegative()) {
            throw new InvalidAmountException("El depósito inicial no puede ser negativo");
        }
        if (!dailyTransferLimit.isPositive()) {
            throw new InvalidAmountException("El límite diario debe ser mayor que cero");
        }
        return new Account(AccountId.newId(), owner, currency, initialDeposit, dailyTransferLimit, AccountStatus.ACTIVE);
    }

    /** Reconstruye una cuenta existente desde la persistencia. */
    public static Account reconstitute(AccountId id, CustomerId owner, Currency currency, Money balance,
                                       Money dailyTransferLimit, AccountStatus status) {
        return new Account(id, owner, currency, balance, dailyTransferLimit, status);
    }

    void debit(Money amount) {
        ensureActive();
        if (amount.isGreaterThan(balance)) {
            throw new InsufficientFundsException(id, balance, amount);
        }
        balance = balance.subtract(amount);
    }

    void credit(Money amount) {
        ensureActive();
        balance = balance.add(amount);
    }

    public void block() {
        status = AccountStatus.BLOCKED;
    }

    public boolean isOwnedBy(CustomerId customer) {
        return owner.equals(customer);
    }

    void ensureActive() {
        if (status != AccountStatus.ACTIVE) {
            throw new AccountBlockedException(id);
        }
    }

    public AccountId id() {
        return id;
    }

    public CustomerId owner() {
        return owner;
    }

    public Currency currency() {
        return currency;
    }

    public Money balance() {
        return balance;
    }

    public Money dailyTransferLimit() {
        return dailyTransferLimit;
    }

    public AccountStatus status() {
        return status;
    }
}
