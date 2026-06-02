package com.gubee.stock.domain.model;

import java.time.Instant;

public class StockBalance {

    private String accountId;
    private String sku;
    private int availableQuantity;
    private Instant lastUpdatedAt;

    public StockBalance(String accountId, String sku, int availableQuantity) {
        this.accountId = accountId;
        this.sku = sku;
        this.availableQuantity = availableQuantity;
        this.lastUpdatedAt = Instant.now();
    }

    public StockBalance(String accountId, String sku, int availableQuantity, Instant lastUpdatedAt) {
        this.accountId = accountId;
        this.sku = sku;
        this.availableQuantity = availableQuantity;
        this.lastUpdatedAt = lastUpdatedAt;
    }

    public int decrement(int quantity) {
        int before = this.availableQuantity;
        this.availableQuantity = Math.max(0, this.availableQuantity - quantity);
        this.lastUpdatedAt = Instant.now();
        return before;
    }

    public int increment(int quantity) {
        int before = this.availableQuantity;
        this.availableQuantity += quantity;
        this.lastUpdatedAt = Instant.now();
        return before;
    }

    public int setAbsolute(int quantity) {
        int before = this.availableQuantity;
        this.availableQuantity = quantity;
        this.lastUpdatedAt = Instant.now();
        return before;
    }

    public boolean isInsufficient(int requested) {
        return this.availableQuantity < requested;
    }

    public String getAccountId() { return accountId; }
    public String getSku() { return sku; }
    public int getAvailableQuantity() { return availableQuantity; }
    public Instant getLastUpdatedAt() { return lastUpdatedAt; }
}
