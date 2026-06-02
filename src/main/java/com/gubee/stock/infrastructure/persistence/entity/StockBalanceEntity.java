package com.gubee.stock.infrastructure.persistence.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_balance",
        uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "sku"}))
public class StockBalanceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "sku", nullable = false)
    private String sku;

    @Column(name = "available_quantity", nullable = false)
    private int availableQuantity;

    @Column(name = "last_updated_at", nullable = false)
    private Instant lastUpdatedAt;

    public StockBalanceEntity() {}

    public Long getId() { return id; }
    public String getAccountId() { return accountId; }
    public String getSku() { return sku; }
    public int getAvailableQuantity() { return availableQuantity; }
    public Instant getLastUpdatedAt() { return lastUpdatedAt; }

    public void setId(Long id) { this.id = id; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public void setSku(String sku) { this.sku = sku; }
    public void setAvailableQuantity(int availableQuantity) { this.availableQuantity = availableQuantity; }
    public void setLastUpdatedAt(Instant lastUpdatedAt) { this.lastUpdatedAt = lastUpdatedAt; }
}
