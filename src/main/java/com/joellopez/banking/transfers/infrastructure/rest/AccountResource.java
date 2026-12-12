package com.joellopez.banking.transfers.infrastructure.rest;

import com.joellopez.banking.transfers.application.command.OpenAccountCommand;
import com.joellopez.banking.transfers.application.port.in.AccountQueries;
import com.joellopez.banking.transfers.application.port.in.OpenAccountUseCase;
import com.joellopez.banking.transfers.application.query.AccountBalanceView;
import com.joellopez.banking.transfers.application.query.StatementLineView;
import com.joellopez.banking.transfers.domain.model.AccountId;
import com.joellopez.banking.transfers.infrastructure.rest.Dtos.AccountCreatedResponse;
import com.joellopez.banking.transfers.infrastructure.rest.Dtos.OpenAccountRequest;
import com.joellopez.banking.transfers.infrastructure.security.CurrentRequester;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import jakarta.ws.rs.core.Context;
import java.net.URI;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.security.SecurityRequirement;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/accounts")
@Tag(name = "Cuentas")
@SecurityRequirement(name = "oidc")
@RolesAllowed({CurrentRequester.CUSTOMER, CurrentRequester.OPERATOR})
public class AccountResource {

    private final OpenAccountUseCase openAccount;
    private final AccountQueries queries;
    private final CurrentRequester requester;

    public AccountResource(OpenAccountUseCase openAccount, AccountQueries queries, CurrentRequester requester) {
        this.openAccount = openAccount;
        this.queries = queries;
        this.requester = requester;
    }

    @POST
    @Operation(summary = "Abre una cuenta para el usuario autenticado (u otro titular, si es operador)")
    public Response open(@Valid @NotNull OpenAccountRequest request, @Context UriInfo uri) {
        AccountId id = openAccount.handle(new OpenAccountCommand(requester.get(), request.ownerId(),
                request.currency(), request.initialDeposit()));
        URI location = uri.getAbsolutePathBuilder().path(id.toString()).path("balance").build();
        return Response.created(location).entity(new AccountCreatedResponse(id.toString())).build();
    }

    @GET
    @Operation(summary = "Lista las cuentas del usuario autenticado")
    public List<AccountBalanceView> mine() {
        return queries.myAccounts(requester.get());
    }

    @GET
    @Path("{id}/balance")
    @Operation(summary = "Saldo de una cuenta propia (los operadores pueden ver cualquiera)")
    public AccountBalanceView balance(@PathParam("id") @Pattern(regexp = "^[0-9a-fA-F-]{36}$") String id) {
        return queries.balance(requester.get(), AccountId.of(id));
    }

    @GET
    @Path("{id}/statement")
    @Operation(summary = "Últimos movimientos de una cuenta")
    public List<StatementLineView> statement(@PathParam("id") @Pattern(regexp = "^[0-9a-fA-F-]{36}$") String id,
                                             @QueryParam("limit") @DefaultValue("50") @Min(1) @Max(200) int limit) {
        return queries.statement(requester.get(), AccountId.of(id), limit);
    }
}
