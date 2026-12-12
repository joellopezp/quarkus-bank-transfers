package com.joellopez.banking.transfers.infrastructure.security;

import com.joellopez.banking.transfers.application.Requester;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.RequestScoped;

/**
 * Traduce la identidad validada por OIDC al concepto de la aplicación.
 * El nombre del principal sale del claim configurado en quarkus.oidc.token.principal-claim
 * ("oid" en Microsoft Entra ID, "preferred_username" en el Keycloak local).
 */
@RequestScoped
public class CurrentRequester {

    public static final String CUSTOMER = "customer";
    public static final String OPERATOR = "operator";

    private final SecurityIdentity identity;

    public CurrentRequester(SecurityIdentity identity) {
        this.identity = identity;
    }

    public Requester get() {
        String id = identity.getPrincipal().getName();
        return identity.hasRole(OPERATOR) ? Requester.operator(id) : Requester.customer(id);
    }
}
