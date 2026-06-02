package com.gubee.stock.infrastructure.persistence.repository;

import com.gubee.stock.infrastructure.persistence.entity.OrderTrackingEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface JpaOrderTrackingRepository extends JpaRepository<OrderTrackingEntity, Long> {

    Optional<OrderTrackingEntity> findByAccountIdAndExternalOrderIdAndSku(
            String accountId, String externalOrderId, String sku);
}
