package com.gubee.stock.application.port.in;

import com.gubee.stock.domain.model.StockBalance;
import com.gubee.stock.domain.model.StockEvent;
import com.gubee.stock.domain.model.StockHistory;

import java.util.List;
import java.util.Optional;

public interface QueryStockUseCase {
    Optional<StockBalance> getBalance(String accountId, String sku);
    List<StockHistory> getHistory(String accountId, String sku);
    List<StockEvent> getEventsByStatus(String status);
    List<StockEvent> getInconsistencies();
}
