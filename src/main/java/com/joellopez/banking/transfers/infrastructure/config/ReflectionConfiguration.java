package com.joellopez.banking.transfers.infrastructure.config;

import com.joellopez.banking.transfers.application.query.AccountBalanceView;
import com.joellopez.banking.transfers.application.query.StatementLineView;
import io.quarkus.runtime.annotations.RegisterForReflection;

/**
 * En el ejecutable nativo de GraalVM la reflexión debe declararse por adelantado.
 * Las vistas viven en la capa de aplicación (sin dependencias de Quarkus), así que se registran aquí.
 */
@RegisterForReflection(targets = {AccountBalanceView.class, StatementLineView.class})
public class ReflectionConfiguration {
}
