package com.joellopez.banking.transfers.infrastructure.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.joellopez.banking.transfers.application.port.out.OutboxPort;
import com.joellopez.banking.transfers.domain.event.AccountOpened;
import com.joellopez.banking.transfers.domain.event.DomainEvent;
import com.joellopez.banking.transfers.domain.event.TransferCompleted;
import com.joellopez.banking.transfers.infrastructure.persistence.OutboxEventEntity;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/** Guarda el evento en la tabla outbox_events, dentro de la transacción del caso de uso. */
@ApplicationScoped
public class JpaOutbox implements OutboxPort {

    private final EntityManager em;
    private final ObjectMapper mapper;

    public JpaOutbox(EntityManager em, ObjectMapper mapper) {
        this.em = em;
        this.mapper = mapper;
    }

    @Override
    public void enqueue(DomainEvent event) {
        UUID id = UUID.randomUUID();
        IntegrationEvent message = new IntegrationEvent(id.toString(), event.type(), 1, event.aggregateId(),
                event.occurredAt(), dataOf(event));

        OutboxEventEntity row = new OutboxEventEntity();
        row.id = id;
        row.aggregateId = event.aggregateId();
        row.eventType = event.type();
        row.payload = toJson(message);
        row.createdAt = event.occurredAt();
        em.persist(row);
    }

    private static Map<String, Object> dataOf(DomainEvent event) {
        Map<String, Object> data = new LinkedHashMap<>();
        switch (event) {
            case TransferCompleted t -> {
                data.put("transferId", t.transferId().toString());
                data.put("sourceAccountId", t.source().toString());
                data.put("targetAccountId", t.target().toString());
                data.put("amount", t.amount().toPlainString());
                data.put("currency", t.currency().name());
            }
            case AccountOpened a -> {
                data.put("accountId", a.accountId().toString());
                data.put("currency", a.currency().name());
            }
        }
        return data;
    }

    private String toJson(IntegrationEvent message) {
        try {
            return mapper.writeValueAsString(message);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("No se pudo serializar el evento " + message.eventType(), e);
        }
    }
}
