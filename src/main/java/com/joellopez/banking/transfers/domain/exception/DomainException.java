package com.joellopez.banking.transfers.domain.exception;

/** Violación de una regla de negocio. El código se expone en la respuesta HTTP. */
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
