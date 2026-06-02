package com.gubee.stock.infrastructure.persistence.repository;

import com.gubee.stock.domain.model.EventStatus;
import com.gubee.stock.domain.model.EventType;
import com.gubee.stock.infrastructure.persistence.entity.StockEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JpaStockEventRepository extends JpaRepository<StockEventEntity, String> {

    Optional<StockEventEntity> findByEventId(String eventId);

    List<StockEventEntity> findByStatus(EventStatus status);

    Optional<StockEventEntity> findByAccountIdAndExternalOrderIdAndSkuAndStatusAndType(
            String accountId, String externalOrderId, String sku, EventStatus status, EventType type);
}
