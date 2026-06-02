package com.gubee.stock.domain.model;

import java.time.Instant;

public class StockHistory {

    private String accountId;
    private String sku;
    private String eventId;
    private EventType eventType;
    private String marketplace;
    private int quantityBefore;
    private int quantityAfter;
    private int delta;
    private String description;
    private Instant occurredAt;

    public StockHistory(String accountId, String sku, String eventId, EventType eventType,
                        String marketplace, int quantityBefore, int quantityAfter, String description,
                        Instant occurredAt) {
        this.accountId = accountId;
        this.sku = sku;
        this.eventId = eventId;
        this.eventType = eventType;
        this.marketplace = marketplace;
        this.quantityBefore = quantityBefore;
        this.quantityAfter = quantityAfter;
        this.delta = quantityAfter - quantityBefore;
        this.description = description;
        this.occurredAt = occurredAt;
    }

    public String getAccountId() { return accountId; }
    public String getSku() { return sku; }
    public String getEventId() { return eventId; }
    public EventType getEventType() { return eventType; }
    public String getMarketplace() { return marketplace; }
    public int getQuantityBefore() { return quantityBefore; }
    public int getQuantityAfter() { return quantityAfter; }
    public int getDelta() { return delta; }
    public String getDescription() { return description; }
    public Instant getOccurredAt() { return occurredAt; }
}
