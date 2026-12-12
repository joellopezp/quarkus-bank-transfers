package com.joellopez.banking.transfers.infrastructure.rest;

import com.joellopez.banking.transfers.domain.model.Currency;
import com.joellopez.banking.transfers.domain.model.Transfer;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import org.eclipse.microprofile.openapi.annotations.media.Schema;

/** Contratos HTTP. Se mantienen separados del dominio para poder versionar la API. */
public final class Dtos {

    private static final String UUID_REGEX = "^[0-9a-fA-F-]{36}$";

    private Dtos() {
    }

    @Schema(description = "Apertura de cuenta")
    public record OpenAccountRequest(
            @NotNull Currency currency,
            @PositiveOrZero @Digits(integer = 17, fraction = 2) BigDecimal initialDeposit,
            @Schema(description = "Solo para operadores: titular de la cuenta") @Size(max = 64) String ownerId) {
    }

    public record AccountCreatedResponse(String accountId) {
    }

    @Schema(description = "Orden de transferencia entre cuentas de la misma moneda")
    public record TransferRequest(
            @NotNull @Pattern(regexp = UUID_REGEX) String sourceAccountId,
            @NotNull @Pattern(regexp = UUID_REGEX) String targetAccountId,
            @NotNull @DecimalMin(value = "0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
            @NotNull Currency currency,
            @Size(max = 140) String description) {
    }

    public record TransferResponse(
            String transferId,
            String sourceAccountId,
            String targetAccountId,
            BigDecimal amount,
            String currency,
            String description,
            Instant executedAt) {

        static TransferResponse from(Transfer t) {
            return new TransferResponse(t.id().toString(), t.source().toString(), t.target().toString(),
                    t.amount().amount(), t.amount().currency().name(), t.description(), t.executedAt());
        }
    }

    /** Respuesta de error según RFC 9457 (Problem Details). */
    public record Problem(String type, String title, int status, String detail, String code) {
    }
}
