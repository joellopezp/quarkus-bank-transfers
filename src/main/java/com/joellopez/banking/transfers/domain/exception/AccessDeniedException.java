package com.joellopez.banking.transfers.domain.exception;

/** El usuario autenticado intenta operar sobre una cuenta que no es suya. */
public class AccessDeniedException extends DomainException {

    public AccessDeniedException(String message) {
        super("ACCESS_DENIED", message);
    }
}
