package com.joellopez.banking.transfers.application;

import com.joellopez.banking.transfers.domain.model.CustomerId;

/**
 * Quién hace la solicitud, ya autenticado. Un cliente solo opera sus cuentas;
 * un operador puede consultar cualquiera.
 */
public record Requester(CustomerId id, boolean operator) {

    public static Requester customer(String id) {
        return new Requester(new CustomerId(id), false);
    }

    public static Requester operator(String id) {
        return new Requester(new CustomerId(id), true);
    }
}
