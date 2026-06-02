package com.gubee.stock.infrastructure.adapter.in;

import com.gubee.stock.domain.model.EventType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;

public class EventRequest {

    @NotBlank
    private String eventId;

    @NotNull
    private EventType type;

    @NotNull
    private Instant occurredAt;

    @NotBlank
    private String accountId;

    @NotBlank
    private String sku;

    private String marketplace;
    private String externalOrderId;
    private Integer quantity;
    private Integer available;
    private Integer quantitySent;
    private String reason;

    public String getEventId() { return eventId; }
    public EventType getType() { return type; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getAccountId() { return accountId; }
    public String getSku() { return sku; }
    public String getMarketplace() { return marketplace; }
    public String getExternalOrderId() { return externalOrderId; }
    public Integer getQuantity() { return quantity; }
    public Integer getAvailable() { return available; }
    public Integer getQuantitySent() { return quantitySent; }
    public String getReason() { return reason; }

    public void setEventId(String eventId) { this.eventId = eventId; }
    public void setType(EventType type) { this.type = type; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }
    public void setAccountId(String accountId) { this.accountId = accountId; }
    public void setSku(String sku) { this.sku = sku; }
    public void setMarketplace(String marketplace) { this.marketplace = marketplace; }
    public void setExternalOrderId(String externalOrderId) { this.externalOrderId = externalOrderId; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }
    public void setAvailable(Integer available) { this.available = available; }
    public void setQuantitySent(Integer quantitySent) { this.quantitySent = quantitySent; }
    public void setReason(String reason) { this.reason = reason; }
}
