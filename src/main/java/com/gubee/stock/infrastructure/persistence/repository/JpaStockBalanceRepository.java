package com.gubee.stock.infrastructure.persistence.repository;

import com.gubee.stock.infrastructure.persistence.entity.StockBalanceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

public interface JpaStockBalanceRepository extends JpaRepository<StockBalanceEntity, Long> {

    Optional<StockBalanceEntity> findByAccountIdAndSku(String accountId, String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM StockBalanceEntity b WHERE b.accountId = :accountId AND b.sku = :sku")
    Optional<StockBalanceEntity> findByAccountIdAndSkuForUpdate(String accountId, String sku);
}
