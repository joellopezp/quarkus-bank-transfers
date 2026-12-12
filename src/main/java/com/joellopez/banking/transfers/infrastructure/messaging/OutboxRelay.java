package com.joellopez.banking.transfers.infrastructure.messaging;

import com.joellopez.banking.transfers.infrastructure.persistence.OutboxEventEntity;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.runtime.Startup;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import java.util.List;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Relay del patrón Transactional Outbox: lee eventos pendientes y los publica en Kafka.
 * FOR UPDATE SKIP LOCKED permite correr varias réplicas del servicio sin publicar dos veces
 * el mismo evento. La entrega es "al menos una vez": los consumidores deben deduplicar por eventId.
 */
@Startup
@ApplicationScoped
public class OutboxRelay {

    private static final Logger LOG = Logger.getLogger(OutboxRelay.class);

    private final EntityManager em;
    private final KafkaEventPublisher publisher;
    private final Clock clock;
    private final int batchSize;
    private final Counter published;
    private final Counter failed;

    public OutboxRelay(EntityManager em, KafkaEventPublisher publisher, Clock clock, MeterRegistry registry,
                       @ConfigProperty(name = "bank.outbox.batch-size", defaultValue = "50") int batchSize) {
        this.em = em;
        this.publisher = publisher;
        this.clock = clock;
        this.batchSize = batchSize;
        this.published = Counter.builder("bank.outbox.published").description("Eventos publicados en Kafka").register(registry);
        this.failed = Counter.builder("bank.outbox.failed").description("Intentos de publicación fallidos").register(registry);
    }

    @Scheduled(every = "${bank.outbox.interval:2s}", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void relay() {
        int sent;
        do {
            sent = QuarkusTransaction.requiringNew().call(this::publishBatch);
        } while (sent == batchSize);
    }

    @SuppressWarnings("unchecked")
    int publishBatch() {
        List<OutboxEventEntity> pending = em.createNativeQuery("""
                        select * from outbox_events
                        where published_at is null
                        order by created_at
                        limit :limit
                        for update skip locked""", OutboxEventEntity.class)
                .setParameter("limit", batchSize)
                .getResultList();

        int sent = 0;
        for (OutboxEventEntity event : pending) {
            try {
                publisher.publish(event.aggregateId, event.payload);
                event.publishedAt = clock.instant();
                published.increment();
                sent++;
            } catch (RuntimeException e) {
                // Conservamos el orden: si un evento falla, los siguientes esperan al próximo ciclo.
                event.attempts++;
                event.lastError = truncate(e.toString());
                failed.increment();
                LOG.warnf("No se pudo publicar el evento %s (intento %d): %s", event.id, event.attempts, e.getMessage());
                break;
            }
        }
        return sent;
    }

    private static String truncate(String text) {
        return text.length() <= 500 ? text : text.substring(0, 500);
    }
}
