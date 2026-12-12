package com.joellopez.banking.transfers.infrastructure.messaging;

import io.smallrye.mutiny.TimeoutException;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.reactive.messaging.kafka.Record;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Duration;
import org.eclipse.microprofile.faulttolerance.CircuitBreaker;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Channel;

/**
 * Publica un evento en Kafka y espera la confirmación del broker.
 * Reintenta fallos transitorios y, si Kafka sigue caído, abre el circuito para no
 * saturarlo: el relay volverá a intentar en la siguiente ejecución.
 */
@ApplicationScoped
public class KafkaEventPublisher {

    private static final Duration ACK_TIMEOUT = Duration.ofSeconds(5);

    private final MutinyEmitter<Record<String, String>> emitter;

    public KafkaEventPublisher(@Channel("bank-events") MutinyEmitter<Record<String, String>> emitter) {
        this.emitter = emitter;
    }

    @Retry(maxRetries = 2, delay = 200, jitter = 100, retryOn = {RuntimeException.class, TimeoutException.class})
    @CircuitBreaker(requestVolumeThreshold = 4, failureRatio = 0.5, delay = 10_000, successThreshold = 2)
    public void publish(String key, String payload) {
        emitter.send(Record.of(key, payload)).await().atMost(ACK_TIMEOUT);
    }
}
