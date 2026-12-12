package com.joellopez.banking.transfers.infrastructure;

import com.joellopez.banking.transfers.application.Requester;
import com.joellopez.banking.transfers.application.command.OpenAccountCommand;
import com.joellopez.banking.transfers.application.port.in.OpenAccountUseCase;
import com.joellopez.banking.transfers.domain.model.Currency;
import jakarta.enterprise.context.ApplicationScoped;
import java.math.BigDecimal;

/** Abre cuentas directamente por el caso de uso (como lo haría un operador) para preparar cada prueba. */
@ApplicationScoped
public class TestData {

    private final OpenAccountUseCase openAccount;

    public TestData(OpenAccountUseCase openAccount) {
        this.openAccount = openAccount;
    }

    public String account(String owner, String balance) {
        return openAccount.handle(new OpenAccountCommand(Requester.operator("test-operator"), owner, Currency.PEN,
                new BigDecimal(balance))).toString();
    }
}
