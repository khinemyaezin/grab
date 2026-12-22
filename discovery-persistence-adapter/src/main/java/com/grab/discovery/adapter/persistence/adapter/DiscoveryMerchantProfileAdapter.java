package com.grab.discovery.adapter.persistence.adapter;

import com.grab.discovery.adapter.persistence.entity.DiscoveryMerchantProfileEntity;
import com.grab.discovery.adapter.persistence.repository.jpa.DiscoveryMerchantProfileJpaRepository;
import com.grab.discovery.application.port.outbound.MerchantProfilePort;
import com.grab.framework.id.Id;
import com.grab.framework.support.PersistenceExecutor;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class DiscoveryMerchantProfileAdapter implements MerchantProfilePort {

    private static final String RESOURCE = "DiscoveryMerchantProfileEntity";

    private final DiscoveryMerchantProfileJpaRepository profiles;
    private final PersistenceExecutor executor;

    @Override
    public Optional<String> findSellerType(Id merchantId) {
        if (merchantId == null || merchantId.getValue() == null || merchantId.getValue().isBlank()) {
            return Optional.empty();
        }
        return executor.query(
                RESOURCE,
                () -> profiles.findById(merchantId.getValue()).map(DiscoveryMerchantProfileEntity::getSellerType)
        );
    }

    @Override
    public void upsertSellerType(Id merchantId, String sellerType, Instant updatedAt) {
        if (merchantId == null || merchantId.getValue() == null || merchantId.getValue().isBlank()) {
            return;
        }
        if (sellerType == null || sellerType.isBlank()) {
            return;
        }
        Instant timestamp = updatedAt == null ? Instant.now() : updatedAt;
        executor.command(RESOURCE, () -> {
            DiscoveryMerchantProfileEntity entity = profiles.findById(merchantId.getValue())
                    .orElseGet(() -> {
                        DiscoveryMerchantProfileEntity created = new DiscoveryMerchantProfileEntity();
                        created.setMerchantId(merchantId.getValue());
                        return created;
                    });
            if (entity.getUpdatedAt() != null && entity.getUpdatedAt().isAfter(timestamp)) {
                return;
            }
            entity.setSellerType(sellerType.trim());
            entity.setUpdatedAt(timestamp);
            profiles.saveAndFlush(entity);
        });
    }
}
