package com.joellopez.banking.transfers.domain.model;

/**
 * Identidad del cliente tal como la entrega el proveedor de identidad
 * (en Microsoft Entra ID, el claim "oid" del usuario).
 */
public record CustomerId(String value) {

    public CustomerId {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("customerId es obligatorio");
        }
    }

    @Override
    public String toString() {
        return value;
    }
}
