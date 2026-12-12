package com.joellopez.banking.transfers.application.port.out;

import com.joellopez.banking.transfers.domain.event.DomainEvent;

/**
 * Guarda el evento en la misma transacción que el cambio de negocio.
 * Un proceso aparte lo publica en Kafka: así no se pierde ni se publica un evento de algo que no ocurrió.
 */
public interface OutboxPort {

    void enqueue(DomainEvent event);
}
