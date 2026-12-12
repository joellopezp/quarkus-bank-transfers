package com.joellopez.banking.transfers.infrastructure.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class AccountEntity extends PanacheEntityBase {

    @Id
    public UUID id;

    @Column(name = "owner_id", nullable = false, length = 64)
    public String ownerId;

    @Column(nullable = false, length = 3)
    public String currency;

    @Column(nullable = false, precision = 19, scale = 2)
    public BigDecimal balance;

    @Column(name = "daily_limit", nullable = false, precision = 19, scale = 2)
    public BigDecimal dailyLimit;

    @Column(nullable = false, length = 16)
    public String status;

    @Column(name = "created_at", nullable = false)
    public Instant createdAt;

    /** Bloqueo optimista adicional: si alguien escribe la cuenta fuera del flujo con bloqueo pesimista, se detecta. */
    @Version
    public long version;
}
