package com.gubee.stock.infrastructure.adapter.out;

import com.gubee.stock.application.port.out.StockBalanceRepository;
import com.gubee.stock.domain.model.StockBalance;
import com.gubee.stock.infrastructure.persistence.entity.StockBalanceEntity;
import com.gubee.stock.infrastructure.persistence.repository.JpaStockBalanceRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class StockBalancePersistenceAdapter implements StockBalanceRepository {

    private final JpaStockBalanceRepository jpaRepository;

    public StockBalancePersistenceAdapter(JpaStockBalanceRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<StockBalance> findByAccountIdAndSku(String accountId, String sku) {
        return jpaRepository.findByAccountIdAndSku(accountId, sku).map(this::toDomain);
    }

    @Override
    public Optional<StockBalance> findByAccountIdAndSkuForUpdate(String accountId, String sku) {
        return jpaRepository.findByAccountIdAndSkuForUpdate(accountId, sku).map(this::toDomain);
    }

    @Override
    public StockBalance save(StockBalance balance) {
        StockBalanceEntity entity = jpaRepository
                .findByAccountIdAndSku(balance.getAccountId(), balance.getSku())
                .orElseGet(StockBalanceEntity::new);

        entity.setAccountId(balance.getAccountId());
        entity.setSku(balance.getSku());
        entity.setAvailableQuantity(balance.getAvailableQuantity());
        entity.setLastUpdatedAt(balance.getLastUpdatedAt());

        jpaRepository.save(entity);
        return balance;
    }

    private StockBalance toDomain(StockBalanceEntity entity) {
        return new StockBalance(
                entity.getAccountId(),
                entity.getSku(),
                entity.getAvailableQuantity(),
                entity.getLastUpdatedAt());
    }
}
