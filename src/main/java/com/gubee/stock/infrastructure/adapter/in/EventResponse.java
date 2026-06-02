package com.gubee.stock.infrastructure.adapter.in;

import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.EventType;
import com.gubee.stock.domain.model.StockEvent;

import java.time.Instant;

public class EventResponse {

    private String eventId;
    private EventType type;
    private EventStatus status;
    private String statusReason;
    private String accountId;
    private String sku;
    private Instant receivedAt;

    public static EventResponse from(StockEvent event) {
        EventResponse r = new EventResponse();
        r.eventId = event.getEventId();
        r.type = event.getType();
        r.status = event.getStatus();
        r.statusReason = event.getStatusReason();
        r.accountId = event.getAccountId();
        r.sku = event.getSku();
        r.receivedAt = event.getReceivedAt();
        return r;
    }

    public String getEventId() { return eventId; }
    public EventType getType() { return type; }
    public EventStatus getStatus() { return status; }
    public String getStatusReason() { return statusReason; }
    public String getAccountId() { return accountId; }
    public String getSku() { return sku; }
    public Instant getReceivedAt() { return receivedAt; }
}
