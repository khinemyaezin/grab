package com.catalog.adapter.persistence.adapter;

import com.catalog.adapter.persistence.entity.CatalogMerchantAvailabilityEntity;
import com.catalog.adapter.persistence.repository.CatalogMerchantAvailabilityJpaRepository;
import com.catalog.domain.port.outbound.MerchantAvailabilityRepository;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Optional;

@RequiredArgsConstructor
public class MerchantAvailabilityRepositoryAdapter implements MerchantAvailabilityRepository {

    private final CatalogMerchantAvailabilityJpaRepository availability;

    @Override
    public void upsert(String merchantId, String status, String merchantType) {
        upsert(merchantId, status, merchantType, Instant.now());
    }

    @Override
    public void upsert(String merchantId, String status, String merchantType, Instant occurredAt) {
        Instant effectiveTimestamp = occurredAt == null ? Instant.now() : occurredAt;
        Optional<CatalogMerchantAvailabilityEntity> existingOpt = availability.findByMerchantId(merchantId);
        if (existingOpt.isPresent()) {
            CatalogMerchantAvailabilityEntity existing = existingOpt.get();
            Instant lastUpdated = existing.getUpdatedAt();
            if (lastUpdated != null && occurredAt != null && occurredAt.isBefore(lastUpdated)) {
                return;
            }
            existing.setStatus(status);
            if (merchantType != null && !merchantType.isBlank()) {
                existing.setMerchantType(merchantType);
            }
            existing.setUpdatedAt(effectiveTimestamp);
            availability.save(existing);
            return;
        }
        CatalogMerchantAvailabilityEntity entity = new CatalogMerchantAvailabilityEntity();
        entity.setMerchantId(merchantId);
        entity.setStatus(status);
        if (merchantType != null && !merchantType.isBlank()) {
            entity.setMerchantType(merchantType);
        }
        entity.setUpdatedAt(effectiveTimestamp);
        availability.save(entity);
    }
}
