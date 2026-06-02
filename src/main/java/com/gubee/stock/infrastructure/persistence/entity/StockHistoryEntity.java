package com.gubee.stock.infrastructure.persistence.entity;

import com.gubee.stock.domain.model.EventType;
import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "stock_history")
public class StockHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "account_id", nullable = false)
    private String accountId;

    @Column(name = "sku", nullable = false)
    private String sku;

    @Column(name = "event_id", nullable = false)
    private String eventId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private EventType eventType;

    @Column(name = "marketplace")
    private String marketplace;

    @Column(name = "quantity_before", nullable = false)
    private int quantityBefore;

    @Column(name = "quantity_after", nullable = false)
    private int quantityAfter;

    @Column(name = "delta", nullable = false)
    private int delta;

    @Column(name = "description", length = 512)
    private String description;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    public StockHistoryEntity() {}

    public Long getId() { return id; }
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

    public void setId(Long id) { this.id = id; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public void setSku(String sku) { this.sku = sku; }
    public void setEventId(String eventId) { this.eventId = eventId; }
    public void setEventType(EventType eventType) { this.eventType = eventType; }
    public void setMarketplace(String marketplace) { this.marketplace = marketplace; }
    public void setQuantityBefore(int quantityBefore) { this.quantityBefore = quantityBefore; }
    public void setQuantityAfter(int quantityAfter) { this.quantityAfter = quantityAfter; }
    public void setDelta(int delta) { this.delta = delta; }
    public void setDescription(String description) { this.description = description; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
}
