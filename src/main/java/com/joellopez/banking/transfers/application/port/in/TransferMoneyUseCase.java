package com.joellopez.banking.transfers.application.port.in;

import com.joellopez.banking.transfers.application.command.TransferMoneyCommand;
import com.joellopez.banking.transfers.application.command.TransferResult;

public interface TransferMoneyUseCase {

    TransferResult handle(TransferMoneyCommand command);
}
