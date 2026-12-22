package com.grab.discovery.application.port.outbound;

import com.grab.framework.id.Id;

import java.time.Instant;
import java.util.Optional;

public interface MerchantProfilePort {
    Optional<String> findSellerType(Id merchantId);

    void upsertSellerType(Id merchantId, String sellerType, Instant updatedAt);
}
