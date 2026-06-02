package com.gubee.stock.infrastructure.adapter.in;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.gubee.stock.application.port.in.ProcessEventUseCase;
import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.EventType;
import com.gubee.stock.domain.model.StockEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class KafkaEventConsumerTest {

    @Mock
    private ProcessEventUseCase processEventUseCase;

    private KafkaEventConsumer consumer;
    private ObjectMapper objectMapper;

    @BeforeEach
    void setUp() {
        objectMapper = new ObjectMapper();
        objectMapper.registerModule(new JavaTimeModule());
        consumer = new KafkaEventConsumer(processEventUseCase, objectMapper);
    }

    @Test
    void validMessage_delegatesToUseCase() throws Exception {
        StockEvent processed = StockEvent.of("evt-001", EventType.ORDER_CREATED, Instant.now(), "acc", "SKU");
        processed.markProcessed();
        when(processEventUseCase.process(any())).thenReturn(processed);

        String message = """
                {
                  "eventId": "evt-001",
                  "type": "ORDER_CREATED",
                  "occurredAt": "2026-05-30T10:00:00Z",
                  "accountId": "acc",
                  "sku": "SKU",
                  "marketplace": "ML",
                  "externalOrderId": "ML-001",
                  "quantity": 2
                }
                """;

        consumer.consume(message);
        verify(processEventUseCase).process(any());
    }

    @Test
    void invalidMessage_doesNotThrow() {
        consumer.consume("{ invalid json }");
        verifyNoInteractions(processEventUseCase);
    }

    @Test
    void stockAdjustedMessage_delegatesToUseCase() throws Exception {
        StockEvent processed = StockEvent.of("adj-001", EventType.STOCK_ADJUSTED, Instant.now(), "acc", "SKU");
        processed.markProcessed();
        when(processEventUseCase.process(any())).thenReturn(processed);

        String message = """
                {
                  "eventId": "adj-001",
                  "type": "STOCK_ADJUSTED",
                  "occurredAt": "2026-05-30T10:00:00Z",
                  "accountId": "acc",
                  "sku": "SKU",
                  "available": 50,
                  "reason": "manual"
                }
                """;

        consumer.consume(message);
        verify(processEventUseCase).process(any());
    }

    @Test
    void kafkaCancelledMessage_delegatesToUseCase() throws Exception {
        StockEvent pending = StockEvent.of("can-001", EventType.ORDER_CANCELLED, Instant.now(), "acc", "SKU");
        pending.markPending("out-of-order");
        when(processEventUseCase.process(any())).thenReturn(pending);

        String message = """
                {
                  "eventId": "can-001",
                  "type": "ORDER_CANCELLED",
                  "occurredAt": "2026-05-30T10:00:00Z",
                  "accountId": "acc",
                  "sku": "SKU",
                  "marketplace": "ML",
                  "externalOrderId": "ML-001",
                  "quantity": 3
                }
                """;

        consumer.consume(message);
        verify(processEventUseCase).process(any());
    }

    @Test
    void useCaseThrowsException_doesNotPropagate() throws Exception {
        when(processEventUseCase.process(any())).thenThrow(new RuntimeException("DB error"));

        String message = """
                {
                  "eventId": "evt-002",
                  "type": "ORDER_CREATED",
                  "occurredAt": "2026-05-30T10:00:00Z",
                  "accountId": "acc",
                  "sku": "SKU",
                  "marketplace": "ML",
                  "externalOrderId": "ML-002",
                  "quantity": 1
                }
                """;

        consumer.consume(message);
    }
}
