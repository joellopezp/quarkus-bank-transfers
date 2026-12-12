package com.joellopez.banking.transfers.domain.event;

import java.time.Instant;

/** Hecho de negocio ya ocurrido. Se publica a Kafka mediante el patrón Outbox. */
public sealed interface DomainEvent permits AccountOpened, TransferCompleted {

    String aggregateId();

    String type();

    Instant occurredAt();
}
