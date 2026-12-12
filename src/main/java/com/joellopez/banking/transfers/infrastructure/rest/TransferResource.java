package com.joellopez.banking.transfers.infrastructure.rest;

import com.joellopez.banking.transfers.application.command.TransferMoneyCommand;
import com.joellopez.banking.transfers.application.command.TransferResult;
import com.joellopez.banking.transfers.application.port.in.TransferMoneyUseCase;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.infrastructure.rest.Dtos.TransferRequest;
import com.joellopez.banking.transfers.infrastructure.rest.Dtos.TransferResponse;
import com.joellopez.banking.transfers.infrastructure.security.CurrentRequester;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.parameters.Parameter;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/transfers")
@Tag(name = "Transferencias")
@SecurityRequirement(name = "oidc")
public class TransferResource {

    static final String IDEMPOTENCY_HEADER = "Idempotency-Key";
    static final String REPLAYED_HEADER = "Idempotent-Replayed";

    private final TransferMoneyUseCase transferMoney;
    private final CurrentRequester requester;

    public TransferResource(TransferMoneyUseCase transferMoney, CurrentRequester requester) {
        this.transferMoney = transferMoney;
        this.requester = requester;
    }

    @POST
    @RolesAllowed(CurrentRequester.CUSTOMER)
    @Operation(summary = "Transfiere dinero desde una cuenta propia",
            description = "Idempotente: reintentar con la misma Idempotency-Key devuelve la transferencia original.")
    public Response transfer(
            @Parameter(description = "Clave única por intento de negocio (p. ej. un UUID generado por el cliente)")
            @HeaderParam(IDEMPOTENCY_HEADER) @NotBlank @Size(max = 64) String idempotencyKey,
            @Valid @NotNull TransferRequest request) {

        TransferResult result = transferMoney.handle(new TransferMoneyCommand(requester.get(), idempotencyKey,
                AccountId.of(request.sourceAccountId()), AccountId.of(request.targetAccountId()),
                request.amount(), request.currency(), request.description()));

        TransferResponse body = TransferResponse.from(result.transfer());
        if (result.replayed()) {
            return Response.ok(body).header(REPLAYED_HEADER, "true").build();
        }
        return Response.created(URI.create("/transfers/" + body.transferId())).entity(body).build();
    }
}
