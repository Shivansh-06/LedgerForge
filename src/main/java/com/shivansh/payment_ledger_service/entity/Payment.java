package com.shivansh.payment_ledger_service.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
    name = "payments",
    uniqueConstraints = @UniqueConstraint(
        name = "uk_payments_idempotency_key",
        columnNames = "idempotency_key"
    )
)
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(
        mappedBy = "payment",
        cascade = CascadeType.ALL,
        orphanRemoval = true
    )
    private List<LedgerEntry> ledgerEntries = new ArrayList<>();

    protected Payment() {
        // Required by JPA
    }

    public Payment(
        String idempotencyKey,
        BigDecimal amount,
        String currency,
        PaymentStatus status,
        Instant createdAt
    ) {
        this.idempotencyKey = idempotencyKey;
        this.amount = amount;
        this.currency = currency;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() {
        return id;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCurrency() {
        return currency;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<LedgerEntry> getLedgerEntries() {
        return ledgerEntries;
    }
    
    public void markCompleted() {
        this.status = PaymentStatus.COMPLETED;
    }

    public void addLedgerEntry(LedgerEntry ledgerEntry) {
        ledgerEntries.add(ledgerEntry);
        ledgerEntry.setPayment(this);
    }
}