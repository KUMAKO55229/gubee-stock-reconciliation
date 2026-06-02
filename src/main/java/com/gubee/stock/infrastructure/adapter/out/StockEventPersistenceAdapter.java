package com.gubee.stock.infrastructure.adapter.out;

import com.gubee.stock.application.port.out.StockEventRepository;
import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.EventType;
import com.gubee.stock.domain.model.StockEvent;
import com.gubee.stock.infrastructure.persistence.entity.StockEventEntity;
import com.gubee.stock.infrastructure.persistence.repository.JpaStockEventRepository;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

@Component
public class StockEventPersistenceAdapter implements StockEventRepository {

    private final JpaStockEventRepository jpaRepository;

    public StockEventPersistenceAdapter(JpaStockEventRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<StockEvent> findByEventId(String eventId) {
        return jpaRepository.findByEventId(eventId).map(this::toDomain);
    }

    @Override
    public StockEvent save(StockEvent event) {
        StockEventEntity entity = jpaRepository.findByEventId(event.getEventId())
                .orElseGet(StockEventEntity::new);

        entity.setEventId(event.getEventId());
        entity.setType(event.getType());
        entity.setOccurredAt(event.getOccurredAt());
        entity.setReceivedAt(event.getReceivedAt());
        entity.setAccountId(event.getAccountId());
        entity.setSku(event.getSku());
        entity.setMarketplace(event.getMarketplace());
        entity.setExternalOrderId(event.getExternalOrderId());
        entity.setQuantity(event.getQuantity());
        entity.setAvailable(event.getAvailable());
        entity.setQuantitySent(event.getQuantitySent());
        entity.setReason(event.getReason());
        entity.setStatus(event.getStatus());
        entity.setStatusReason(event.getStatusReason());

        jpaRepository.save(entity);
        return event;
    }

    @Override
    public List<StockEvent> findByStatus(EventStatus status) {
        return jpaRepository.findByStatus(status).stream().map(this::toDomain).toList();
    }

    @Override
    public Optional<StockEvent> findPendingCancellation(String accountId, String externalOrderId, String sku) {
        return jpaRepository.findByAccountIdAndExternalOrderIdAndSkuAndStatusAndType(
                        accountId, externalOrderId, sku, EventStatus.PENDING, EventType.ORDER_CANCELLED)
                .map(this::toDomain);
    }

    private StockEvent toDomain(StockEventEntity e) {
        StockEvent event = StockEvent.of(e.getEventId(), e.getType(), e.getOccurredAt(),
                e.getAccountId(), e.getSku());
        event.setMarketplace(e.getMarketplace());
        event.setExternalOrderId(e.getExternalOrderId());
        event.setQuantity(e.getQuantity());
        event.setAvailable(e.getAvailable());
        event.setQuantitySent(e.getQuantitySent());
        event.setReason(e.getReason());
        event.setStatus(e.getStatus());
        event.setStatusReason(e.getStatusReason());
        event.setReceivedAt(e.getReceivedAt());
        return event;
    }
}
