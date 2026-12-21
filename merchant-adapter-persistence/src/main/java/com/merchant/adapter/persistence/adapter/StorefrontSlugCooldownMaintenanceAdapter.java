package com.merchant.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.merchant.adapter.persistence.entity.StorefrontSlugCooldownEntity;
import com.merchant.adapter.persistence.entity.meta.StorefrontSlugCooldownEntity_;
import com.merchant.application.port.outbound.StorefrontSlugCooldownMaintenancePort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaDelete;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public class StorefrontSlugCooldownMaintenanceAdapter implements StorefrontSlugCooldownMaintenancePort {
    private final EntityManager entityManager;
    private final PersistenceExecutor executor;

    @Override
    public int purgeExpiredCooldowns(Instant now, int batchSize) {
        return executor.command("StorefrontSlugCooldown", () -> {
            CriteriaBuilder cb = entityManager.getCriteriaBuilder();
            CriteriaQuery<String> selectQuery = cb.createQuery(String.class);
            Root<StorefrontSlugCooldownEntity> selectRoot = selectQuery.from(StorefrontSlugCooldownEntity.class);
            selectQuery.select(selectRoot.get(StorefrontSlugCooldownEntity_.SLUG));
            selectQuery.where(cb.lessThanOrEqualTo(selectRoot.get(StorefrontSlugCooldownEntity_.EXPIRES_AT), now));
            List<String> expiredSlugs = entityManager.createQuery(selectQuery)
                    .setMaxResults(batchSize)
                    .getResultList();
            if (expiredSlugs.isEmpty()) {
                return 0;
            }
            CriteriaDelete<StorefrontSlugCooldownEntity> deleteQuery = cb.createCriteriaDelete(StorefrontSlugCooldownEntity.class);
            Root<StorefrontSlugCooldownEntity> deleteRoot = deleteQuery.from(StorefrontSlugCooldownEntity.class);
            deleteQuery.where(deleteRoot.get(StorefrontSlugCooldownEntity_.SLUG).in(expiredSlugs));
            return entityManager.createQuery(deleteQuery).executeUpdate();
        });
    }
}
