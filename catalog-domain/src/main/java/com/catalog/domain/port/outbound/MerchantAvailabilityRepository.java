package com.catalog.domain.port.outbound;

import java.time.Instant;

public interface MerchantAvailabilityRepository {
    void upsert(String merchantId, String status, String merchantType);

    default void upsert(String merchantId, String status, String merchantType, Instant occurredAt) {
        upsert(merchantId, status, merchantType);
    }
}
