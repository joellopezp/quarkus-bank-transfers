package com.joellopez.banking.transfers.domain.exception;

/** Se reutilizó una clave de idempotencia con datos distintos a los de la solicitud original. */
public class IdempotencyConflictException extends DomainException {

    public IdempotencyConflictException(String key) {
        super("IDEMPOTENCY_CONFLICT",
                "La clave de idempotencia " + key + " ya se usó para una transferencia distinta");
    }
}
