package com.gubee.stock.infrastructure.adapter.in;

import com.gubee.stock.application.port.in.ProcessEventUseCase;
import com.gubee.stock.application.port.in.QueryStockUseCase;
import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.StockEvent;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/events")
@Tag(name = "Events", description = "Event ingestion and query endpoints")
public class EventController {

    private final ProcessEventUseCase processEventUseCase;
    private final QueryStockUseCase queryStockUseCase;

    public EventController(ProcessEventUseCase processEventUseCase,
                            QueryStockUseCase queryStockUseCase) {
        this.processEventUseCase = processEventUseCase;
        this.queryStockUseCase = queryStockUseCase;
    }

    @PostMapping
    @Operation(summary = "Submit a stock or order event for processing")
    public ResponseEntity<EventResponse> submitEvent(@Valid @RequestBody EventRequest request) {
        StockEvent event = toEvent(request);
        StockEvent result = processEventUseCase.process(event);

        HttpStatus httpStatus = switch (result.getStatus()) {
            case PROCESSED, IGNORED -> HttpStatus.OK;
            case PENDING -> HttpStatus.ACCEPTED;
            case INCONSISTENT -> HttpStatus.UNPROCESSABLE_ENTITY;
        };

        return ResponseEntity.status(httpStatus).body(EventResponse.from(result));
    }

    @GetMapping
    @Operation(summary = "List events by status (PROCESSED, IGNORED, PENDING, INCONSISTENT)")
    public ResponseEntity<List<EventResponse>> getEventsByStatus(
            @RequestParam(required = false) String status) {
        List<StockEvent> events = (status != null)
                ? queryStockUseCase.getEventsByStatus(status)
                : queryStockUseCase.getEventsByStatus("PROCESSED");
        return ResponseEntity.ok(events.stream().map(EventResponse::from).toList());
    }

    @GetMapping("/inconsistencies")
    @Operation(summary = "List all INCONSISTENT events for seller triage")
    public ResponseEntity<List<EventResponse>> getInconsistencies() {
        List<StockEvent> events = queryStockUseCase.getInconsistencies();
        return ResponseEntity.ok(events.stream().map(EventResponse::from).toList());
    }

    private StockEvent toEvent(EventRequest req) {
        StockEvent event = StockEvent.of(req.getEventId(), req.getType(),
                req.getOccurredAt(), req.getAccountId(), req.getSku());
        event.setMarketplace(req.getMarketplace());
        event.setExternalOrderId(req.getExternalOrderId());
        event.setQuantity(req.getQuantity());
        event.setAvailable(req.getAvailable());
        event.setQuantitySent(req.getQuantitySent());
        event.setReason(req.getReason());
        return event;
    }
}
