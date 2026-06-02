package com.gubee.stock.application.port.out;

import com.gubee.stock.domain.model.OrderTracking;

import java.util.Optional;

public interface OrderTrackingRepository {
    Optional<OrderTracking> findByAccountIdAndExternalOrderIdAndSku(
            String accountId, String externalOrderId, String sku);
    OrderTracking save(OrderTracking order);
}
