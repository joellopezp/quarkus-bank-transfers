package com.joellopez.banking.transfers.infrastructure.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "transfers")
public class TransferEntity extends PanacheEntityBase {

    @Id
    public UUID id;

    @Column(name = "source_account_id", nullable = false)
    public UUID sourceAccountId;

    @Column(name = "target_account_id", nullable = false)
    public UUID targetAccountId;

    @Column(nullable = false, precision = 19, scale = 2)
    public BigDecimal amount;

    @Column(nullable = false, length = 3)
    public String currency;

    @Column(name = "requested_by", nullable = false, length = 64)
    public String requestedBy;

    @Column(name = "idempotency_key", nullable = false, length = 64)
    public String idempotencyKey;

    @Column(length = 140)
    public String description;

    @Column(name = "executed_at", nullable = false)
    public Instant executedAt;
}
