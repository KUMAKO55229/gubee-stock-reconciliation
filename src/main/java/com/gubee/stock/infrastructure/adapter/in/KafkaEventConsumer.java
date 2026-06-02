package com.gubee.stock.infrastructure.adapter.in;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gubee.stock.application.port.in.ProcessEventUseCase;
import com.gubee.stock.domain.model.StockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "stock.kafka.enabled", havingValue = "true", matchIfMissing = false)
public class KafkaEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(KafkaEventConsumer.class);

    private final ProcessEventUseCase processEventUseCase;
    private final ObjectMapper objectMapper;

    public KafkaEventConsumer(ProcessEventUseCase processEventUseCase, ObjectMapper objectMapper) {
        this.processEventUseCase = processEventUseCase;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "${stock.kafka.topic:stock-events}", groupId = "${stock.kafka.group-id:stock-reconciliation}")
    public void consume(String message) {
        try {
            EventRequest request = objectMapper.readValue(message, EventRequest.class);
            StockEvent event = toEvent(request);
            StockEvent result = processEventUseCase.process(event);
            log.info("kafka_event_processed eventId={} status={}", result.getEventId(), result.getStatus());
        } catch (Exception e) {
            log.error("kafka_event_failed message={} error={}", message, e.getMessage(), e);
        }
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
