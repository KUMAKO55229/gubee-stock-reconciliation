package com.gubee.stock.infrastructure.persistence.entity;

import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.EventType;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_event")
public class StockEventEntity {

    @Id
    @Column(name = "event_id", nullable = false, unique = true)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private EventType type;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "received_at", nullable = false)
    private Instant receivedAt;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "sku", nullable = false)
    private String sku;

    @Column(name = "marketplace")
    private String marketplace;

    @Column(name = "external_order_id")
    private String externalOrderId;

    @Column(name = "quantity")
    private Integer quantity;

    @Column(name = "available")
    private Integer available;

    @Column(name = "quantity_sent")
    private Integer quantitySent;

    @Column(name = "reason")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private EventStatus status;

    @Column(name = "status_reason", length = 512)
    private String statusReason;

    public StockEventEntity() {}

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

    public void setEventId(String eventId) { this.eventId = eventId; }
    public void setType(EventType type) { this.type = type; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public void setReceivedAt(Instant receivedAt) { this.receivedAt = receivedAt; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public void setSku(String sku) { this.sku = sku; }
    public void setMarketplace(String marketplace) { this.marketplace = marketplace; }
    public void setExternalOrderId(String externalOrderId) { this.externalOrderId = externalOrderId; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public void setAvailable(Integer available) { this.available = available; }
    public void setQuantitySent(Integer quantitySent) { this.quantitySent = quantitySent; }
    public void setReason(String reason) { this.reason = reason; }
    public void setStatus(EventStatus status) { this.status = status; }
    public void setStatusReason(String statusReason) { this.statusReason = statusReason; }
}
