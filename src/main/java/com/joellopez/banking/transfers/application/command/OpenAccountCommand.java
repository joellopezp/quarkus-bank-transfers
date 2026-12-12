package com.joellopez.banking.transfers.application.command;

import com.joellopez.banking.transfers.application.Requester;
import com.joellopez.banking.transfers.domain.model.Currency;
import java.math.BigDecimal;

/**
 * @param ownerId solo lo usa un operador para abrir una cuenta a nombre de otro cliente;
 *                si lo envía un cliente, se ignora y la cuenta queda a su nombre.
 * @param initialDeposit solo un operador puede registrarlo; un cliente abre su cuenta en cero.
 */
public record OpenAccountCommand(Requester requester, String ownerId, Currency currency, BigDecimal initialDeposit) {
}
