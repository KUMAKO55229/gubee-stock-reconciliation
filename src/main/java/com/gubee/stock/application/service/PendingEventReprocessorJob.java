package com.gubee.stock.application.service;

import com.gubee.stock.application.port.out.OrderTrackingRepository;
import com.gubee.stock.application.port.out.StockEventRepository;
import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.EventType;
import com.gubee.stock.domain.model.OrderTracking;
import com.gubee.stock.domain.model.StockEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class PendingEventReprocessorJob {

    private static final Logger log = LoggerFactory.getLogger(PendingEventReprocessorJob.class);

    private final StockEventRepository eventRepository;
    private final OrderTrackingRepository orderTrackingRepository;

    public PendingEventReprocessorJob(StockEventRepository eventRepository,
                                       OrderTrackingRepository orderTrackingRepository) {
        this.eventRepository = eventRepository;
        this.orderTrackingRepository = orderTrackingRepository;
    }

    @Scheduled(fixedDelayString = "${stock.pending.reprocessor.interval-ms:60000}")
    public void reprocess() {
        List<StockEvent> pending = eventRepository.findByStatus(EventStatus.PENDING);
        if (pending.isEmpty()) {
            return;
        }

        log.info("pending_reprocessor count={}", pending.size());

        for (StockEvent event : pending) {
            if (event.getType() != EventType.ORDER_CANCELLED) {
                continue;
            }

            Optional<OrderTracking> trackingOpt = orderTrackingRepository
                    .findByAccountIdAndExternalOrderIdAndSku(
                            event.getAccountId(), event.getExternalOrderId(), event.getSku());

            if (trackingOpt.isEmpty()) {
                continue;
            }

            OrderTracking tracking = trackingOpt.get();
            if (!tracking.isStockRestored()) {
                continue;
            }

            event.markProcessed();
            event.setStatusReason("Pending cancel closed by scheduler");
            eventRepository.save(event);
            log.info("pending_reprocessor closed eventId={} orderId={}",
                    event.getEventId(), event.getExternalOrderId());
        }
    }
}
