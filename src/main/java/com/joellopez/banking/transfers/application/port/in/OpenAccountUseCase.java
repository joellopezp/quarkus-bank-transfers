package com.joellopez.banking.transfers.application.port.in;

import com.joellopez.banking.transfers.application.command.OpenAccountCommand;
import com.joellopez.banking.transfers.domain.model.AccountId;

public interface OpenAccountUseCase {

    AccountId handle(OpenAccountCommand command);
}
