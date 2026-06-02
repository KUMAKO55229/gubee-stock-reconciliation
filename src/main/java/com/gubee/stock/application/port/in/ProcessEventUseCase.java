package com.gubee.stock.application.port.in;

import com.gubee.stock.domain.model.StockEvent;

public interface ProcessEventUseCase {
    StockEvent process(StockEvent event);
}
