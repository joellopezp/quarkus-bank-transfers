package com.joellopez.banking.transfers.infrastructure.rest;

import com.joellopez.banking.transfers.domain.exception.DomainException;
import com.joellopez.banking.transfers.infrastructure.rest.Dtos.Problem;
import jakarta.persistence.OptimisticLockException;
import jakarta.persistence.PersistenceException;
import jakarta.ws.rs.core.Response;
import org.hibernate.exception.ConstraintViolationException;
import org.jboss.logging.Logger;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/** Traduce errores de negocio y de concurrencia a respuestas HTTP con formato Problem Details. */
public class ErrorMappers {

    private static final Logger LOG = Logger.getLogger(ErrorMappers.class);

    private static final String PROBLEM_JSON = "application/problem+json";

    @ServerExceptionMapper
    public Response domain(DomainException e) {
        int status = switch (e.code()) {
            case "ACCOUNT_NOT_FOUND" -> 404;
            case "ACCESS_DENIED" -> 403;
            case "IDEMPOTENCY_CONFLICT" -> 409;
            case "INVALID_AMOUNT", "SAME_ACCOUNT" -> 400;
            default -> 422; // fondos insuficientes, límite diario, moneda distinta, cuenta bloqueada
        };
        return problem(status, e.code(), e.getMessage());
    }

    @ServerExceptionMapper
    public Response persistence(PersistenceException e) {
        if (e instanceof OptimisticLockException || hasCause(e, ConstraintViolationException.class)) {
            return problem(409, "CONCURRENT_REQUEST",
                    "Otra solicitud modificó los mismos datos al mismo tiempo; reintente con la misma Idempotency-Key");
        }
        LOG.error("Error de persistencia no esperado", e);
        return problem(500, "INTERNAL_ERROR", "Error interno al procesar la solicitud");
    }

    private static Response problem(int status, String code, String detail) {
        Problem body = new Problem("https://github.com/joellopezp/quarkus-bank-transfers/blob/main/docs/errors.md#"
                + code.toLowerCase().replace('_', '-'), title(status),
                status, detail, code);
        return Response.status(status).type(PROBLEM_JSON).entity(body).build();
    }

    private static String title(int status) {
        return switch (status) {
            case 400 -> "Bad Request";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 409 -> "Conflict";
            case 422 -> "Unprocessable Content";
            default -> "Internal Server Error";
        };
    }

    private static boolean hasCause(Throwable e, Class<? extends Throwable> type) {
        for (Throwable t = e; t != null; t = t.getCause()) {
            if (type.isInstance(t)) {
                return true;
            }
        }
        return false;
    }
}
