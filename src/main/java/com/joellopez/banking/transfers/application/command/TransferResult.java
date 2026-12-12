package com.joellopez.banking.transfers.application.command;

import com.joellopez.banking.transfers.domain.model.Transfer;

/** @param replayed true si la solicitud repetía una clave de idempotencia ya procesada. */
public record TransferResult(Transfer transfer, boolean replayed) {
}
