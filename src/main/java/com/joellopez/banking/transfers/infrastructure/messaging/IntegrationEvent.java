package com.joellopez.banking.transfers.infrastructure.messaging;

import io.quarkus.runtime.annotations.RegisterForReflection;
import java.time.Instant;
import java.util.Map;

/**
 * Formato público del evento que sale a Kafka. Es un contrato distinto al evento de dominio:
 * el dominio puede evolucionar sin romper a los consumidores.
 */
@RegisterForReflection
public record IntegrationEvent(
        String eventId,
        String eventType,
        int version,
        String aggregateId,
        Instant occurredAt,
        Map<String, Object> data) {
}
