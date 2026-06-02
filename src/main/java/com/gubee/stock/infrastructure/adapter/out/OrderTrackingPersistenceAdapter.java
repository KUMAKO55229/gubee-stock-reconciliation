package com.gubee.stock.infrastructure.adapter.out;

import com.gubee.stock.application.port.out.OrderTrackingRepository;
import com.gubee.stock.domain.model.OrderTracking;
import com.gubee.stock.infrastructure.persistence.entity.OrderTrackingEntity;
import com.gubee.stock.infrastructure.persistence.repository.JpaOrderTrackingRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class OrderTrackingPersistenceAdapter implements OrderTrackingRepository {

    private final JpaOrderTrackingRepository jpaRepository;

    public OrderTrackingPersistenceAdapter(JpaOrderTrackingRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<OrderTracking> findByAccountIdAndExternalOrderIdAndSku(
            String accountId, String externalOrderId, String sku) {
        return jpaRepository.findByAccountIdAndExternalOrderIdAndSku(accountId, externalOrderId, sku)
                .map(this::toDomain);
    }

    @Override
    public OrderTracking save(OrderTracking order) {
        OrderTrackingEntity entity = jpaRepository
                .findByAccountIdAndExternalOrderIdAndSku(
                        order.getAccountId(), order.getExternalOrderId(), order.getSku())
                .orElseGet(OrderTrackingEntity::new);

        entity.setMarketplace(order.getMarketplace());
        entity.setAccountId(order.getAccountId());
        entity.setExternalOrderId(order.getExternalOrderId());
        entity.setSku(order.getSku());
        entity.setQuantity(order.getQuantity());
        entity.setStatus(order.getStatus());
        entity.setStockRestored(order.isStockRestored());
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(order.getCreatedAt());
        }

        jpaRepository.save(entity);
        return order;
    }

    private OrderTracking toDomain(OrderTrackingEntity e) {
        return new OrderTracking(
                e.getMarketplace(), e.getAccountId(), e.getExternalOrderId(),
                e.getSku(), e.getQuantity(), e.getStatus(),
                e.isStockRestored(), e.getCreatedAt());
    }
}
