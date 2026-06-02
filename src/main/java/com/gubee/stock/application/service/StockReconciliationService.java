package com.gubee.stock.application.service;

import com.gubee.stock.application.port.in.ProcessEventUseCase;
import com.gubee.stock.application.port.in.QueryStockUseCase;
import com.gubee.stock.application.port.out.OrderTrackingRepository;
import com.gubee.stock.application.port.out.StockBalanceRepository;
import com.gubee.stock.application.port.out.StockEventRepository;
import com.gubee.stock.application.port.out.StockHistoryRepository;
import com.gubee.stock.domain.model.*;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class StockReconciliationService implements ProcessEventUseCase, QueryStockUseCase {

    private static final Logger log = LoggerFactory.getLogger(StockReconciliationService.class);

    private final StockBalanceRepository balanceRepository;
    private final StockEventRepository eventRepository;
    private final StockHistoryRepository historyRepository;
    private final OrderTrackingRepository orderTrackingRepository;
    private final MeterRegistry meterRegistry;

    public StockReconciliationService(StockBalanceRepository balanceRepository,
                                       StockEventRepository eventRepository,
                                       StockHistoryRepository historyRepository,
                                       OrderTrackingRepository orderTrackingRepository,
                                       MeterRegistry meterRegistry) {
        this.balanceRepository = balanceRepository;
        this.eventRepository = eventRepository;
        this.historyRepository = historyRepository;
        this.orderTrackingRepository = orderTrackingRepository;
        this.meterRegistry = meterRegistry;
    }

    @Override
    @Transactional
    public StockEvent process(StockEvent event) {
        Optional<StockEvent> existing = eventRepository.findByEventId(event.getEventId());
        if (existing.isPresent()) {
            event.markIgnored("Duplicate eventId, already " + existing.get().getStatus());
            log.info("event_ignored reason=duplicate_event_id eventId={}", event.getEventId());
            meterRegistry.counter("stock.events.total", "status", "IGNORED", "type", event.getType().name()).increment();
            return eventRepository.save(event);
        }

        StockEvent result = switch (event.getType()) {
            case ORDER_CREATED -> handleOrderCreated(event);
            case ORDER_CANCELLED -> handleOrderCancelled(event);
            case STOCK_ADJUSTED -> handleStockAdjusted(event);
            case STOCK_SYNC_SENT -> handleStockSyncSent(event);
            case MARKETPLACE_STOCK_RESTORED -> handleMarketplaceStockRestored(event);
        };

        meterRegistry.counter("stock.events.total", "status", result.getStatus().name(), "type", event.getType().name()).increment();
        return result;
    }

    private StockEvent handleOrderCreated(StockEvent event) {
        Optional<OrderTracking> existingOrder = orderTrackingRepository
                .findByAccountIdAndExternalOrderIdAndSku(
                        event.getAccountId(), event.getExternalOrderId(), event.getSku());

        if (existingOrder.isPresent() && existingOrder.get().getStatus() == OrderStatus.CANCELLED
                && existingOrder.get().isStockRestored()) {
            event.markProcessed();
            recordHistory(event, 0, 0, 0,
                    "ORDER_CREATED after ORDER_CANCELLED, no stock change");
            resolvePendingCancellation(event.getAccountId(), event.getExternalOrderId(), event.getSku());
            log.info("event_processed type=ORDER_CREATED out_of_order accountId={} orderId={}",
                    event.getAccountId(), event.getExternalOrderId());
            return eventRepository.save(event);
        }

        StockBalance balance = getOrCreateBalance(event.getAccountId(), event.getSku());
        StockBalance lockedBalance = balanceRepository.findByAccountIdAndSkuForUpdate(
                event.getAccountId(), event.getSku()).orElse(balance);

        int before = lockedBalance.getAvailableQuantity();
        boolean insufficient = lockedBalance.isInsufficient(event.getQuantity());

        lockedBalance.decrement(event.getQuantity());
        balanceRepository.save(lockedBalance);

        OrderTracking tracking = new OrderTracking(
                event.getMarketplace(), event.getAccountId(),
                event.getExternalOrderId(), event.getSku(),
                event.getQuantity(), OrderStatus.CREATED);
        orderTrackingRepository.save(tracking);

        if (insufficient) {
            String reason = String.format(
                    "Insufficient stock: current=%d requested=%d, floor applied",
                    before, event.getQuantity());
            event.markInconsistent(reason);
            recordHistory(event, before, lockedBalance.getAvailableQuantity(),
                    lockedBalance.getAvailableQuantity() - before, reason);
            log.warn("event_inconsistent type=ORDER_CREATED accountId={} sku={} before={} requested={}",
                    event.getAccountId(), event.getSku(), before, event.getQuantity());
        } else {
            event.markProcessed();
            recordHistory(event, before, lockedBalance.getAvailableQuantity(),
                    lockedBalance.getAvailableQuantity() - before,
                    "ORDER_CREATED marketplace=" + event.getMarketplace() + " orderId=" + event.getExternalOrderId());
            log.info("event_processed type=ORDER_CREATED accountId={} sku={} before={} after={}",
                    event.getAccountId(), event.getSku(), before, lockedBalance.getAvailableQuantity());
        }

        return eventRepository.save(event);
    }

    private StockEvent handleOrderCancelled(StockEvent event) {
        Optional<OrderTracking> trackingOpt = orderTrackingRepository
                .findByAccountIdAndExternalOrderIdAndSku(
                        event.getAccountId(), event.getExternalOrderId(), event.getSku());

        if (trackingOpt.isEmpty()) {
            OrderTracking earlyCancel = new OrderTracking(
                    event.getMarketplace(), event.getAccountId(),
                    event.getExternalOrderId(), event.getSku(),
                    event.getQuantity(), OrderStatus.CANCELLED);
            earlyCancel.markStockRestored();
            orderTrackingRepository.save(earlyCancel);

            event.markPending("ORDER_CANCELLED before ORDER_CREATED");
            log.info("event_pending type=ORDER_CANCELLED accountId={} orderId={}",
                    event.getAccountId(), event.getExternalOrderId());
            return eventRepository.save(event);
        }

        OrderTracking tracking = trackingOpt.get();

        if (tracking.isStockRestored()) {
            String source = tracking.getStatus() == OrderStatus.CANCELLED ? "CANCELLED" : "MARKETPLACE_RESTORED";
            event.markIgnored("Stock already restored for order via " + source);
            log.info("event_ignored reason=duplicate_restore accountId={} orderId={}",
                    event.getAccountId(), event.getExternalOrderId());
            return eventRepository.save(event);
        }

        StockBalance lockedBalance = balanceRepository.findByAccountIdAndSkuForUpdate(
                event.getAccountId(), event.getSku())
                .orElseGet(() -> getOrCreateBalance(event.getAccountId(), event.getSku()));

        int before = lockedBalance.increment(event.getQuantity());
        balanceRepository.save(lockedBalance);

        tracking.markStockRestored();
        orderTrackingRepository.save(tracking);

        event.markProcessed();
        recordHistory(event, before, lockedBalance.getAvailableQuantity(),
                lockedBalance.getAvailableQuantity() - before,
                "ORDER_CANCELLED marketplace=" + event.getMarketplace() + " orderId=" + event.getExternalOrderId());
        log.info("event_processed type=ORDER_CANCELLED accountId={} sku={} before={} after={}",
                event.getAccountId(), event.getSku(), before, lockedBalance.getAvailableQuantity());
        return eventRepository.save(event);
    }

    private StockEvent handleStockAdjusted(StockEvent event) {
        StockBalance lockedBalance = balanceRepository.findByAccountIdAndSkuForUpdate(
                event.getAccountId(), event.getSku())
                .orElseGet(() -> new StockBalance(event.getAccountId(), event.getSku(), 0));

        int before = lockedBalance.setAbsolute(event.getAvailable());
        balanceRepository.save(lockedBalance);

        event.markProcessed();
        recordHistory(event, before, event.getAvailable(), event.getAvailable() - before,
                "STOCK_ADJUSTED reason=" + (event.getReason() != null ? event.getReason() : "manual"));
        log.info("event_processed type=STOCK_ADJUSTED accountId={} sku={} before={} after={}",
                event.getAccountId(), event.getSku(), before, event.getAvailable());
        return eventRepository.save(event);
    }

    private StockEvent handleStockSyncSent(StockEvent event) {
        StockBalance balance = balanceRepository.findByAccountIdAndSku(
                event.getAccountId(), event.getSku())
                .orElseGet(() -> new StockBalance(event.getAccountId(), event.getSku(), 0));

        int current = balance.getAvailableQuantity();
        event.markProcessed();
        recordHistory(event, current, current, 0,
                "STOCK_SYNC_SENT quantitySent=" + event.getQuantitySent());
        log.info("event_processed type=STOCK_SYNC_SENT accountId={} sku={} quantitySent={}",
                event.getAccountId(), event.getSku(), event.getQuantitySent());
        return eventRepository.save(event);
    }

    private StockEvent handleMarketplaceStockRestored(StockEvent event) {
        Optional<OrderTracking> trackingOpt = orderTrackingRepository
                .findByAccountIdAndExternalOrderIdAndSku(
                        event.getAccountId(), event.getExternalOrderId(), event.getSku());

        if (trackingOpt.isPresent() && trackingOpt.get().isStockRestored()) {
            event.markIgnored("Stock already restored for order");
            log.info("event_ignored reason=duplicate_restore accountId={} orderId={}",
                    event.getAccountId(), event.getExternalOrderId());
            return eventRepository.save(event);
        }

        StockBalance lockedBalance = balanceRepository.findByAccountIdAndSkuForUpdate(
                event.getAccountId(), event.getSku())
                .orElseGet(() -> getOrCreateBalance(event.getAccountId(), event.getSku()));

        int before = lockedBalance.increment(event.getQuantity());
        balanceRepository.save(lockedBalance);

        if (trackingOpt.isPresent()) {
            OrderTracking tracking = trackingOpt.get();
            tracking.markStockRestored();
            orderTrackingRepository.save(tracking);
        } else {
            OrderTracking tracking = new OrderTracking(
                    event.getMarketplace(), event.getAccountId(),
                    event.getExternalOrderId(), event.getSku(),
                    event.getQuantity(), OrderStatus.CANCELLED);
            tracking.markStockRestored();
            orderTrackingRepository.save(tracking);
        }

        event.markProcessed();
        recordHistory(event, before, lockedBalance.getAvailableQuantity(),
                lockedBalance.getAvailableQuantity() - before,
                "MARKETPLACE_STOCK_RESTORED marketplace=" + event.getMarketplace() + " orderId=" + event.getExternalOrderId());
        log.info("event_processed type=MARKETPLACE_STOCK_RESTORED accountId={} sku={} before={} after={}",
                event.getAccountId(), event.getSku(), before, lockedBalance.getAvailableQuantity());
        return eventRepository.save(event);
    }

    private StockBalance getOrCreateBalance(String accountId, String sku) {
        return balanceRepository.findByAccountIdAndSku(accountId, sku)
                .orElseGet(() -> new StockBalance(accountId, sku, 0));
    }

    private void resolvePendingCancellation(String accountId, String externalOrderId, String sku) {
        eventRepository.findPendingCancellation(accountId, externalOrderId, sku)
                .ifPresent(pending -> {
                    pending.markProcessed();
                    pending.setStatusReason("Pending cancel closed after ORDER_CREATED");
                    eventRepository.save(pending);
                    log.info("event_resolved pending_eventId={} orderId={}", pending.getEventId(), externalOrderId);
                });
    }

    private void recordHistory(StockEvent event, int before, int after, int delta, String description) {
        StockHistory history = new StockHistory(
                event.getAccountId(), event.getSku(), event.getEventId(),
                event.getType(), event.getMarketplace(),
                before, after, description, event.getOccurredAt());
        historyRepository.save(history);
    }

    @Override
    public Optional<StockBalance> getBalance(String accountId, String sku) {
        return balanceRepository.findByAccountIdAndSku(accountId, sku);
    }

    @Override
    public List<StockHistory> getHistory(String accountId, String sku) {
        return historyRepository.findByAccountIdAndSku(accountId, sku);
    }

    @Override
    public List<StockEvent> getEventsByStatus(String status) {
        EventStatus eventStatus = EventStatus.valueOf(status.toUpperCase());
        return eventRepository.findByStatus(eventStatus);
    }

    @Override
    public List<StockEvent> getInconsistencies() {
        return eventRepository.findByStatus(EventStatus.INCONSISTENT);
    }
}
