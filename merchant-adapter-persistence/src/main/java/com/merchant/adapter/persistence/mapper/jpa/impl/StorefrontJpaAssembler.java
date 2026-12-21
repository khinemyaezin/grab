package com.merchant.adapter.persistence.mapper.jpa.impl;

import com.grab.framework.mapper.IdMapper;
import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.adapter.persistence.entity.StorefrontSlugCooldownEntity;
import com.merchant.adapter.persistence.mapper.jpa.StorefrontEntityMapper;
import com.merchant.domain.aggregate.Storefront;
import com.merchant.domain.valueobject.LifecycleReason;
import com.merchant.domain.valueobject.StorefrontBio;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontMediaAsset;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import com.merchant.domain.valueobject.StorefrontSlugCooldown;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RequiredArgsConstructor
public class StorefrontJpaAssembler {
    private final StorefrontEntityMapper entityMapper;
    private final IdMapper ids;

    public StorefrontEntity toEntity(Storefront source, StorefrontEntity destination) {
        StorefrontEntity entity = destination == null ? new StorefrontEntity() : destination;
        entityMapper.toEntity(source, entity);
        StorefrontBranding branding = source.getBranding();
        entity.setBio(branding.bioValue());
        entity.setLogoStorageKey(branding.logoStorageKeyValue());
        entity.setLogoUrl(branding.logoUrlValue());
        entity.setBannerStorageKey(branding.bannerStorageKeyValue());
        entity.setBannerUrl(branding.bannerUrlValue());
        syncCooldowns(source, entity);
        return entity;
    }

    public Storefront toDomain(StorefrontEntity source) {
        return new Storefront(
                ids.map(source.getUuid()),
                ids.map(source.getMerchantId()),
                new StorefrontName(source.getName()),
                new StorefrontSlug(source.getSlug()),
                toBranding(source),
                source.getStatus(),
                source.isDefaultStorefront(),
                source.getLifecycleReason() == null ? null : new LifecycleReason(source.getLifecycleReason()),
                toCooldowns(source.getSlugCooldowns()),
                source.getCreatedAt(),
                source.getUpdatedAt(),
                source.getVersion()
        );
    }

    private StorefrontBranding toBranding(StorefrontEntity source) {
        return new StorefrontBranding(
                StorefrontBio.ofNullable(source.getBio()),
                toMediaAsset(source.getLogoStorageKey(), source.getLogoUrl()),
                toMediaAsset(source.getBannerStorageKey(), source.getBannerUrl())
        );
    }

    private StorefrontMediaAsset toMediaAsset(String storageKey, String publicUrl) {
        if (storageKey == null || storageKey.isBlank() || publicUrl == null || publicUrl.isBlank()) {
            return null;
        }
        return new StorefrontMediaAsset(new StorefrontMediaKey(storageKey), publicUrl);
    }

    private List<StorefrontSlugCooldown> toCooldowns(List<StorefrontSlugCooldownEntity> entities) {
        if (entities == null || entities.isEmpty()) {
            return List.of();
        }
        return entities.stream()
                .map(entity -> new StorefrontSlugCooldown(
                        new StorefrontSlug(entity.getSlug()),
                        entity.getCreatedAt(),
                        entity.getExpiresAt()
                ))
                .toList();
    }

    private void syncCooldowns(Storefront source, StorefrontEntity entity) {
        List<StorefrontSlugCooldownEntity> currentEntities = entity.getSlugCooldowns();
        Map<String, StorefrontSlugCooldownEntity> existingBySlug = new HashMap<>();
        for (StorefrontSlugCooldownEntity existing : currentEntities) {
            existingBySlug.put(existing.getSlug(), existing);
        }
        List<StorefrontSlugCooldownEntity> nextEntities = new ArrayList<>();
        for (StorefrontSlugCooldown cooldown : source.getSlugCooldowns()) {
            String slugValue = cooldown.slug().value();
            StorefrontSlugCooldownEntity row = existingBySlug.get(slugValue);
            if (row == null) {
                row = new StorefrontSlugCooldownEntity();
                row.setSlug(slugValue);
                row.setStorefront(entity);
                row.setStorefrontUuid(entity.getUuid());
                row.setCreatedAt(cooldown.createdAt());
            }
            row.setExpiresAt(cooldown.expiresAt());
            nextEntities.add(row);
        }
        currentEntities.clear();
        currentEntities.addAll(nextEntities);
    }
}
