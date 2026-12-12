-- Cuentas: el saldo nunca puede quedar negativo, también a nivel de base de datos.
create table accounts (
    id           uuid primary key,
    owner_id     varchar(64)    not null,
    currency     varchar(3)     not null check (currency in ('PEN', 'USD')),
    balance      numeric(19, 2) not null check (balance >= 0),
    daily_limit  numeric(19, 2) not null check (daily_limit > 0),
    status       varchar(16)    not null check (status in ('ACTIVE', 'BLOCKED')),
    created_at   timestamptz    not null,
    version      bigint         not null default 0
);
create index idx_accounts_owner on accounts (owner_id);

create table transfers (
    id                 uuid primary key,
    source_account_id  uuid           not null references accounts (id),
    target_account_id  uuid           not null references accounts (id),
    amount             numeric(19, 2) not null check (amount > 0),
    currency           varchar(3)     not null,
    requested_by       varchar(64)    not null,
    idempotency_key    varchar(64)    not null,
    description        varchar(140),
    executed_at        timestamptz    not null,
    constraint uq_transfers_idempotency unique (requested_by, idempotency_key),
    constraint ck_transfers_distinct check (source_account_id <> target_account_id)
);
create index idx_transfers_source_time on transfers (source_account_id, executed_at);
create index idx_transfers_target_time on transfers (target_account_id, executed_at);

-- Transactional Outbox: se escribe en la misma transacción que la transferencia.
create table outbox_events (
    id            uuid primary key,
    aggregate_id  varchar(64)  not null,
    event_type    varchar(64)  not null,
    payload       jsonb        not null,
    created_at    timestamptz  not null,
    published_at  timestamptz,
    attempts      int          not null default 0,
    last_error    varchar(500)
);
create index idx_outbox_pending on outbox_events (created_at) where published_at is null;
