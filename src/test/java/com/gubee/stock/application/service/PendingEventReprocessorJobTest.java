package com.gubee.stock.application.service;

import com.gubee.stock.application.port.out.OrderTrackingRepository;
import com.gubee.stock.application.port.out.StockEventRepository;
import com.gubee.stock.domain.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PendingEventReprocessorJobTest {

    @Mock private StockEventRepository eventRepository;
    @Mock private OrderTrackingRepository orderTrackingRepository;

    private PendingEventReprocessorJob job;

    @BeforeEach
    void setUp() {
        job = new PendingEventReprocessorJob(eventRepository, orderTrackingRepository);
    }

    @Test
    void noPendingEvents_doesNothing() {
        when(eventRepository.findByStatus(EventStatus.PENDING)).thenReturn(List.of());
        job.reprocess();
        verify(eventRepository, never()).save(any());
    }

    @Test
    void pendingCancellation_orderCompensated_marksProcessed() {
        StockEvent pending = buildPendingCancellation("can-001");
        when(eventRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(eventRepository.findByStatus(EventStatus.PENDING)).thenReturn(List.of(pending));

        OrderTracking tracking = new OrderTracking("ML", "acc", "ML-001", "SKU", 3, OrderStatus.CANCELLED);
        tracking.markStockRestored();
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku("acc", "ML-001", "SKU"))
                .thenReturn(Optional.of(tracking));

        job.reprocess();

        assertThat(pending.getStatus()).isEqualTo(EventStatus.PROCESSED);
        verify(eventRepository).save(pending);
    }

    @Test
    void pendingCancellation_orderStillNotFound_skips() {
        StockEvent pending = buildPendingCancellation("can-002");
        when(eventRepository.findByStatus(EventStatus.PENDING)).thenReturn(List.of(pending));
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.empty());

        job.reprocess();
        assertThat(pending.getStatus()).isEqualTo(EventStatus.PENDING);
        verify(eventRepository, never()).save(any());
    }

    @Test
    void multiplePendingEvents_allChecked() {
        StockEvent p1 = buildPendingCancellation("can-p1");
        StockEvent p2 = buildPendingCancellation("can-p2");
        when(eventRepository.findByStatus(EventStatus.PENDING)).thenReturn(List.of(p1, p2));
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.empty());

        job.reprocess();

        verify(orderTrackingRepository, times(2)).findByAccountIdAndExternalOrderIdAndSku(any(), any(), any());
    }

    @Test
    void nonCancellationPendingEvent_isSkipped() {
        StockEvent event = StockEvent.of("sync-001", EventType.STOCK_SYNC_SENT, Instant.now(), "acc", "SKU");
        event.markPending("test");
        when(eventRepository.findByStatus(EventStatus.PENDING)).thenReturn(List.of(event));

        job.reprocess();
        verifyNoInteractions(orderTrackingRepository);
    }

    @Test
    void pendingCancellation_orderOpen_keepsPending() {
        StockEvent pending = buildPendingCancellation("can-003");
        when(eventRepository.findByStatus(EventStatus.PENDING)).thenReturn(List.of(pending));

        OrderTracking tracking = new OrderTracking("ML", "acc", "ML-001", "SKU", 3, OrderStatus.CREATED);
        when(orderTrackingRepository.findByAccountIdAndExternalOrderIdAndSku(any(), any(), any()))
                .thenReturn(Optional.of(tracking));

        job.reprocess();
        assertThat(pending.getStatus()).isEqualTo(EventStatus.PENDING);
        verify(eventRepository, never()).save(any());
    }

    private StockEvent buildPendingCancellation(String eventId) {
        StockEvent e = StockEvent.of(eventId, EventType.ORDER_CANCELLED, Instant.now(), "acc", "SKU");
        e.setMarketplace("ML");
        e.setExternalOrderId("ML-001");
        e.setQuantity(3);
        e.markPending("test");
        return e;
    }
}
