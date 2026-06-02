package com.gubee.stock.domain.model;

import java.time.Instant;

public class OrderTracking {

    private String marketplace;
    private String accountId;
    private String externalOrderId;
    private String sku;
    private int quantity;
    private OrderStatus status;
    private boolean stockRestored;
    private Instant createdAt;

    public OrderTracking(String marketplace, String accountId, String externalOrderId,
                         String sku, int quantity, OrderStatus status) {
        this.marketplace = marketplace;
        this.accountId = accountId;
        this.externalOrderId = externalOrderId;
        this.sku = sku;
        this.quantity = quantity;
        this.status = status;
        this.stockRestored = false;
        this.createdAt = Instant.now();
    }

    public OrderTracking(String marketplace, String accountId, String externalOrderId,
                         String sku, int quantity, OrderStatus status, boolean stockRestored,
                         Instant createdAt) {
        this.marketplace = marketplace;
        this.accountId = accountId;
        this.externalOrderId = externalOrderId;
        this.sku = sku;
        this.quantity = quantity;
        this.status = status;
        this.stockRestored = stockRestored;
        this.createdAt = createdAt;
    }

    public void markStockRestored() {
        this.stockRestored = true;
        this.status = OrderStatus.CANCELLED;
    }

    public void cancel() {
        this.status = OrderStatus.CANCELLED;
    }

    public boolean isStockRestored() { return stockRestored; }
    public String getMarketplace() { return marketplace; }
    public String getAccountId() { return accountId; }
    public String getExternalOrderId() { return externalOrderId; }
    public String getSku() { return sku; }
    public int getQuantity() { return quantity; }
    public OrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public void setStockRestored(boolean stockRestored) { this.stockRestored = stockRestored; }
}
