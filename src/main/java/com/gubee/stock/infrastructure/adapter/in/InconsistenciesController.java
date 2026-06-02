package com.gubee.stock.infrastructure.adapter.in;

import com.gubee.stock.application.port.in.QueryStockUseCase;
import com.gubee.stock.domain.model.StockEvent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Inconsistencies")
public class InconsistenciesController {

    private final QueryStockUseCase queryStockUseCase;

    public InconsistenciesController(QueryStockUseCase queryStockUseCase) {
        this.queryStockUseCase = queryStockUseCase;
    }

    @GetMapping("/inconsistencies")
    @Operation(summary = "List events with INCONSISTENT status")
    public ResponseEntity<List<EventResponse>> list() {
        List<StockEvent> events = queryStockUseCase.getInconsistencies();
        return ResponseEntity.ok(events.stream().map(EventResponse::from).toList());
    }
}
