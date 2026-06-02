package com.gubee.stock.domain.model;

import java.time.Instant;

public class StockEvent {

    private String eventId;
    private EventType type;
    private Instant occurredAt;
    private Instant receivedAt;
    private String accountId;
    private String sku;
    private String marketplace;
    private String externalOrderId;
    private Integer quantity;
    private Integer available;
    private Integer quantitySent;
    private String reason;
    private EventStatus status;
    private String statusReason;

    private StockEvent() {}

    public static StockEvent of(String eventId, EventType type, Instant occurredAt,
                                 String accountId, String sku) {
        StockEvent e = new StockEvent();
        e.eventId = eventId;
        e.type = type;
        e.occurredAt = occurredAt;
        e.receivedAt = Instant.now();
        e.accountId = accountId;
        e.sku = sku;
        return e;
    }

    public void markProcessed() {
        this.status = EventStatus.PROCESSED;
        this.statusReason = null;
    }

    public void markIgnored(String reason) {
        this.status = EventStatus.IGNORED;
        this.statusReason = reason;
    }

    public void markPending(String reason) {
        this.status = EventStatus.PENDING;
        this.statusReason = reason;
    }

    public void markInconsistent(String reason) {
        this.status = EventStatus.INCONSISTENT;
        this.statusReason = reason;
    }

    public String getEventId() { return eventId; }
    public EventType getType() { return type; }
    public Instant getOccurredAt() { return occurredAt; }
    public Instant getReceivedAt() { return receivedAt; }
    public String getAccountId() { return accountId; }
    public String getSku() { return sku; }
    public String getMarketplace() { return marketplace; }
    public String getExternalOrderId() { return externalOrderId; }
    public Integer getQuantity() { return quantity; }
    public Integer getAvailable() { return available; }
    public Integer getQuantitySent() { return quantitySent; }
    public String getReason() { return reason; }
    public EventStatus getStatus() { return status; }
    public String getStatusReason() { return statusReason; }

    public void setMarketplace(String marketplace) { this.marketplace = marketplace; }
    public void setExternalOrderId(String externalOrderId) { this.externalOrderId = externalOrderId; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public void setAvailable(Integer available) { this.available = available; }
    public void setQuantitySent(Integer quantitySent) { this.quantitySent = quantitySent; }
    public void setReason(String reason) { this.reason = reason; }
    public void setStatus(EventStatus status) { this.status = status; }
    public void setStatusReason(String statusReason) { this.statusReason = statusReason; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
}
