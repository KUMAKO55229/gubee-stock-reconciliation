package com.gubee.stock.infrastructure.adapter.in;

import com.gubee.stock.application.port.in.QueryStockUseCase;
import com.gubee.stock.domain.model.StockBalance;
import com.gubee.stock.domain.model.StockHistory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/stocks")
@Tag(name = "Stocks", description = "Stock balance and history query endpoints")
public class StockController {

    private final QueryStockUseCase queryStockUseCase;

    public StockController(QueryStockUseCase queryStockUseCase) {
        this.queryStockUseCase = queryStockUseCase;
    }

    @GetMapping("/{accountId}/{sku}")
    @Operation(summary = "Get current stock balance for an account+sku")
    public ResponseEntity<Map<String, Object>> getBalance(
            @PathVariable String accountId,
            @PathVariable String sku) {
        return queryStockUseCase.getBalance(accountId, sku)
                .map(b -> ResponseEntity.ok(toMap(b)))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{accountId}/{sku}/history")
    @Operation(summary = "Get full change history for an account+sku")
    public ResponseEntity<List<Map<String, Object>>> getHistory(
            @PathVariable String accountId,
            @PathVariable String sku) {
        List<Map<String, Object>> history = queryStockUseCase.getHistory(accountId, sku)
                .stream().map(this::historyToMap).toList();
        return ResponseEntity.ok(history);
    }

    private Map<String, Object> toMap(StockBalance b) {
        return Map.of(
                "accountId", b.getAccountId(),
                "sku", b.getSku(),
                "availableQuantity", b.getAvailableQuantity(),
                "lastUpdatedAt", b.getLastUpdatedAt());
    }

    private Map<String, Object> historyToMap(StockHistory h) {
        var map = new java.util.LinkedHashMap<String, Object>();
        map.put("eventId", h.getEventId());
        map.put("eventType", h.getEventType());
        map.put("marketplace", h.getMarketplace());
        map.put("quantityBefore", h.getQuantityBefore());
        map.put("quantityAfter", h.getQuantityAfter());
        map.put("delta", h.getDelta());
        map.put("description", h.getDescription());
        map.put("occurredAt", h.getOccurredAt());
        return map;
    }
}
