package com.gubee.stock.application.service;

import com.gubee.stock.application.port.out.OrderTrackingRepository;
import com.gubee.stock.application.port.out.StockBalanceRepository;
import com.gubee.stock.application.port.out.StockEventRepository;
import com.gubee.stock.application.port.out.StockHistoryRepository;
import com.gubee.stock.domain.model.*;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@org.mockito.junit.jupiter.MockitoSettings(strictness = org.mockito.quality.Strictness.LENIENT)
class StockReconciliationServiceTest {

    @Mock private StockBalanceRepository balanceRepository;
    @Mock private StockEventRepository eventRepository;
    @Mock private StockHistoryRepository historyRepository;
    @Mock private OrderTrackingRepository orderTrackingRepository;

    private StockReconciliationService service;

    @BeforeEach
    void setUp() {
        MeterRegistry meterRegistry = new SimpleMeterRegistry();
        service = new StockReconciliationService(
                balanceRepository, eventRepository, historyRepository,
                orderTrackingRepository, meterRegistry);

        when(eventRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(historyRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(orderTrackingRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(balanceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void duplicateEventId_returnsIgnored() {
        StockEvent existing = buildAdjustEvent("evt-001");
        existing.markProcessed();
        when(eventRepository.findByEventId("evt-001")).thenReturn(Optional.of(existing));

        StockEvent event = buildAdjustEvent("evt-001");
        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.IGNORED);
        assertThat(result.getStatusReason()).contains("Duplicate eventId");
    }

    @Test
    void stockAdjusted_setsAbsoluteBalance() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        when(balanceRepository.findByAccountIdAndSkuForUpdate("acc", "SKU"))
                .thenReturn(Optional.of(new StockBalance("acc", "SKU", 5)));

        StockEvent event = buildAdjustEvent("adj-001");
        event.setAvailable(10);

        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.PROCESSED);
        verify(balanceRepository).save(argThat(b -> b.getAvailableQuantity() == 10));
    }

    @Test
    void orderCreated_decrementsStock() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.empty());
        when(balanceRepository.findByAccountIdAndSkuForUpdate("acc", "SKU"))
                .thenReturn(Optional.of(new StockBalance("acc", "SKU", 10)));

        StockEvent event = buildOrderCreatedEvent("ord-001", 3);
        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.PROCESSED);
        verify(balanceRepository).save(argThat(b -> b.getAvailableQuantity() == 7));
    }

    @Test
    void orderCreated_insufficientStock_returnsInconsistent() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.empty());
        when(balanceRepository.findByAccountIdAndSkuForUpdate("acc", "SKU"))
                .thenReturn(Optional.of(new StockBalance("acc", "SKU", 2)));

        StockEvent event = buildOrderCreatedEvent("ord-001", 10);
        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.INCONSISTENT);
        assertThat(result.getStatusReason()).contains("Insufficient stock");
        verify(balanceRepository).save(argThat(b -> b.getAvailableQuantity() == 0));
    }

    @Test
    void orderCancelled_noExistingOrder_returnsPending() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.empty());

        StockEvent event = buildOrderCancelledEvent("can-001", 3);
        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.PENDING);
        verify(balanceRepository, never()).save(any());
    }

    @Test
    void orderCancelled_stockAlreadyRestored_returnsIgnored() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        OrderTracking existing = new OrderTracking("ML", "acc", "ML-001", "SKU", 3, OrderStatus.CANCELLED);
        existing.markStockRestored();
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.of(existing));

        StockEvent event = buildOrderCancelledEvent("can-002", 3);
        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.IGNORED);
        assertThat(result.getStatusReason()).contains("already restored");
        verify(balanceRepository, never()).save(any());
    }

    @Test
    void stockSyncSent_doesNotChangeBalance() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        when(balanceRepository.findByAccountIdAndSku("acc", "SKU"))
                .thenReturn(Optional.of(new StockBalance("acc", "SKU", 50)));

        StockEvent event = StockEvent.of("sync-001", EventType.STOCK_SYNC_SENT,
                Instant.now(), "acc", "SKU");
        event.setQuantitySent(48);
        event.setMarketplace("ML");

        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.PROCESSED);
        verify(balanceRepository, never()).save(any());
    }

    @Test
    void marketplaceRestored_alreadyRestored_returnsIgnored() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        OrderTracking existing = new OrderTracking("ML", "acc", "ML-001", "SKU", 4, OrderStatus.CANCELLED);
        existing.markStockRestored();
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.of(existing));

        StockEvent event = buildMarketplaceRestoredEvent("rest-001", 4);
        StockEvent result = service.process(event);

        assertThat(result.getStatus()).isEqualTo(EventStatus.IGNORED);
    }

    @Test
    void outOfOrder_cancelBeforeCreate_thenCreateArrivesNetZero() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());

        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.empty());

        StockEvent cancelEvent = buildOrderCancelledEvent("can-999", 5);
        StockEvent cancelResult = service.process(cancelEvent);
        assertThat(cancelResult.getStatus()).isEqualTo(EventStatus.PENDING);

        OrderTracking earlyCancel = new OrderTracking("ML", "acc", "SHP-999", "SKU", 5, OrderStatus.CANCELLED);
        earlyCancel.markStockRestored();
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.of(earlyCancel));
        when(balanceRepository.findByAccountIdAndSku("acc", "SKU"))
                .thenReturn(Optional.of(new StockBalance("acc", "SKU", 10)));

        StockEvent createEvent = buildOrderCreatedEvent("ord-999", 5);
        StockEvent pendingCancel = buildOrderCancelledEvent("can-999", 5);
        pendingCancel.markPending("out of order");
        when(eventRepository.findPendingCancellation("acc", "ML-001", "SKU"))
                .thenReturn(Optional.of(pendingCancel));

        StockEvent createResult = service.process(createEvent);
        assertThat(createResult.getStatus()).isEqualTo(EventStatus.PROCESSED);
        verify(balanceRepository, never()).save(any());
        assertThat(pendingCancel.getStatus()).isEqualTo(EventStatus.PROCESSED);
        verify(eventRepository).save(pendingCancel);
    }

    @Test
    void multipleAccounts_balancesAreIsolated() {
        when(eventRepository.findByEventId(any())).thenReturn(Optional.empty());
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.empty());
        when(balanceRepository.findByAccountIdAndSkuForUpdate("acc-001", "SKU"))
                .thenReturn(Optional.of(new StockBalance("acc-001", "SKU", 10)));

        StockEvent event = StockEvent.of("ord-acc1", EventType.ORDER_CREATED,
                Instant.now(), "acc-001", "SKU");
        event.setMarketplace("ML");
        event.setExternalOrderId("ML-001");
        event.setQuantity(2);

        service.process(event);

        verify(balanceRepository, never()).findByAccountIdAndSkuForUpdate(eq("acc-002"), any());
    }

    private StockEvent buildAdjustEvent(String eventId) {
        StockEvent e = StockEvent.of(eventId, EventType.STOCK_ADJUSTED, Instant.now(), "acc", "SKU");
        e.setAvailable(10);
        return e;
    }

    private StockEvent buildOrderCreatedEvent(String eventId, int quantity) {
        StockEvent e = StockEvent.of(eventId, EventType.ORDER_CREATED, Instant.now(), "acc", "SKU");
        e.setMarketplace("ML");
        e.setExternalOrderId("ML-001");
        e.setQuantity(quantity);
        return e;
    }

    private StockEvent buildOrderCancelledEvent(String eventId, int quantity) {
        StockEvent e = StockEvent.of(eventId, EventType.ORDER_CANCELLED, Instant.now(), "acc", "SKU");
        e.setMarketplace("ML");
        e.setExternalOrderId("SHP-999");
        e.setQuantity(quantity);
        return e;
    }

    private StockEvent buildMarketplaceRestoredEvent(String eventId, int quantity) {
        StockEvent e = StockEvent.of(eventId, EventType.MARKETPLACE_STOCK_RESTORED, Instant.now(), "acc", "SKU");
        e.setMarketplace("ML");
        e.setExternalOrderId("ML-001");
        e.setQuantity(quantity);
        return e;
    }
}
