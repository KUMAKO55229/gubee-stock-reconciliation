package com.gubee.stock.infrastructure.adapter.out;

import com.gubee.stock.application.port.out.StockHistoryRepository;
import com.gubee.stock.domain.model.StockHistory;
import com.gubee.stock.infrastructure.persistence.entity.StockHistoryEntity;
import com.gubee.stock.infrastructure.persistence.repository.JpaStockHistoryRepository;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StockHistoryPersistenceAdapter implements StockHistoryRepository {

    private final JpaStockHistoryRepository jpaRepository;

    public StockHistoryPersistenceAdapter(JpaStockHistoryRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public StockHistory save(StockHistory history) {
        StockHistoryEntity entity = new StockHistoryEntity();
        entity.setAccountId(history.getAccountId());
        entity.setSku(history.getSku());
        entity.setEventId(history.getEventId());
        entity.setEventType(history.getEventType());
        entity.setMarketplace(history.getMarketplace());
        entity.setQuantityBefore(history.getQuantityBefore());
        entity.setQuantityAfter(history.getQuantityAfter());
        entity.setDelta(history.getDelta());
        entity.setDescription(history.getDescription());
        entity.setOccurredAt(history.getOccurredAt());
        jpaRepository.save(entity);
        return history;
    }

    @Override
    public List<StockHistory> findByAccountIdAndSku(String accountId, String sku) {
        return jpaRepository.findByAccountIdAndSkuOrderByOccurredAtAsc(accountId, sku)
                .stream().map(this::toDomain).toList();
    }

    private StockHistory toDomain(StockHistoryEntity e) {
        return new StockHistory(
                e.getAccountId(), e.getSku(), e.getEventId(), e.getEventType(),
                e.getMarketplace(), e.getQuantityBefore(), e.getQuantityAfter(),
                e.getDescription(), e.getOccurredAt());
    }
}
