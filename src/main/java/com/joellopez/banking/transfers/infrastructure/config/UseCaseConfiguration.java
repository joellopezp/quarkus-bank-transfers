package com.joellopez.banking.transfers.infrastructure.config;

import com.joellopez.banking.transfers.application.command.OpenAccountHandler;
import com.joellopez.banking.transfers.application.command.TransferMoneyHandler;
import com.joellopez.banking.transfers.application.port.out.AccountReadModel;
import com.joellopez.banking.transfers.application.port.out.AccountRepository;
import com.joellopez.banking.transfers.application.port.out.OutboxPort;
import com.joellopez.banking.transfers.application.port.out.TransferRepository;
import com.joellopez.banking.transfers.application.query.AccountQueryHandler;
import com.joellopez.banking.transfers.domain.model.TransferService;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.enterprise.inject.Typed;
import jakarta.inject.Singleton;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.ZoneId;
import org.eclipse.microprofile.config.inject.ConfigProperty;

/**
 * Composición: aquí se conectan los casos de uso (Java puro) con los adaptadores de Quarkus.
 * El dominio y la aplicación no conocen CDI; solo esta clase lo hace.
 * Se usa @Singleton porque los handlers son clases final (sin proxy) y @Typed para que el handler "crudo" no compita con su versión transaccional.
 */
@ApplicationScoped
public class UseCaseConfiguration {

    @Produces
    @Singleton
    Clock clock() {
        return Clock.systemUTC();
    }

    @Produces
    @Singleton
    TransferService transferService() {
        return new TransferService();
    }

    @Produces
    @Singleton
    @Typed(TransferMoneyHandler.class)
    TransferMoneyHandler transferMoneyHandler(AccountRepository accounts, TransferRepository transfers,
                                              OutboxPort outbox, TransferService service, Clock clock,
                                              @ConfigProperty(name = "bank.business-zone") ZoneId zone) {
        return new TransferMoneyHandler(accounts, transfers, outbox, service, clock, zone);
    }

    @Produces
    @Singleton
    @Typed(OpenAccountHandler.class)
    OpenAccountHandler openAccountHandler(AccountRepository accounts, OutboxPort outbox, Clock clock,
                                          @ConfigProperty(name = "bank.default-daily-limit") BigDecimal dailyLimit) {
        return new OpenAccountHandler(accounts, outbox, clock, dailyLimit);
    }

    @Produces
    @Singleton
    @Typed(AccountQueryHandler.class)
    AccountQueryHandler accountQueryHandler(AccountReadModel readModel) {
        return new AccountQueryHandler(readModel);
    }
}
