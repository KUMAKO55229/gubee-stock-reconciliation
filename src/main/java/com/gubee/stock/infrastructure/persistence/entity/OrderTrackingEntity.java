package com.gubee.stock.infrastructure.persistence.entity;

import com.gubee.stock.domain.model.OrderStatus;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "order_tracking",
        uniqueConstraints = @UniqueConstraint(columnNames = {"account_id", "external_order_id", "sku"}))
public class OrderTrackingEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "marketplace", nullable = false)
    private String marketplace;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "external_order_id", nullable = false)
    private String externalOrderId;

    @Column(name = "sku", nullable = false)
    private String sku;

    @Column(name = "quantity", nullable = false)
    private int quantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private OrderStatus status;

    @Column(name = "stock_restored", nullable = false)
    private boolean stockRestored;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    public OrderTrackingEntity() {}

    public Long getId() { return id; }
    public String getMarketplace() { return marketplace; }
    public String getAccountId() { return accountId; }
    public String getExternalOrderId() { return externalOrderId; }
    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public OrderStatus getStatus() { return status; }
    public boolean isStockRestored() { return stockRestored; }
    public Instant getCreatedAt() { return createdAt; }

    public void setId(Long id) { this.id = id; }
    public void setMarketplace(String marketplace) { this.marketplace = marketplace; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public void setExternalOrderId(String externalOrderId) { this.externalOrderId = externalOrderId; }
    public void setSku(String sku) { this.sku = sku; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public void setStockRestored(boolean stockRestored) { this.stockRestored = stockRestored; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
