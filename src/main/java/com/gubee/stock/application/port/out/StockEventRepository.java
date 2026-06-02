package com.gubee.stock.application.port.out;

import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.StockEvent;

import java.util.List;
import java.util.Optional;

public interface StockEventRepository {
    Optional<StockEvent> findByEventId(String eventId);
    StockEvent save(StockEvent event);
    List<StockEvent> findByStatus(EventStatus status);
    Optional<StockEvent> findPendingCancellation(String accountId, String externalOrderId, String sku);
}
