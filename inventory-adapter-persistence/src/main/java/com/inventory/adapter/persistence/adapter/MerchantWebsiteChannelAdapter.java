package com.inventory.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.inventory.adapter.persistence.entity.MerchantWebsiteChannelEntity;
import com.inventory.adapter.persistence.repository.jpa.MerchantWebsiteChannelJpaRepository;
import com.inventory.application.port.outbound.MerchantWebsiteChannelPort;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

public class MerchantWebsiteChannelAdapter implements MerchantWebsiteChannelPort {

    private final MerchantWebsiteChannelJpaRepository repository;
    private final PersistenceExecutor persistenceExecutor;

    public MerchantWebsiteChannelAdapter(
            MerchantWebsiteChannelJpaRepository repository,
            PersistenceExecutor persistenceExecutor
    ) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.persistenceExecutor = Objects.requireNonNull(persistenceExecutor, "persistenceExecutor");
    }

    @Override
    public void recordWebsiteChannel(String merchantId, String salesChannelId) {
        if (merchantId == null || merchantId.isBlank() || salesChannelId == null || salesChannelId.isBlank()) {
            return;
        }
        persistenceExecutor.command("MerchantWebsiteChannel", () -> {
            MerchantWebsiteChannelEntity entity = repository.findById(merchantId)
                    .orElseGet(MerchantWebsiteChannelEntity::new);
            entity.setMerchantId(merchantId);
            entity.setSalesChannelId(salesChannelId);
            entity.setUpdatedAt(Instant.now());
            repository.save(entity);
        });
    }

    @Override
    public Optional<String> findWebsiteChannelId(String merchantId) {
        if (merchantId == null || merchantId.isBlank()) {
            return Optional.empty();
        }
        return persistenceExecutor.query("MerchantWebsiteChannel", () ->
                repository.findById(merchantId).map(MerchantWebsiteChannelEntity::getSalesChannelId)
        );
    }
}
