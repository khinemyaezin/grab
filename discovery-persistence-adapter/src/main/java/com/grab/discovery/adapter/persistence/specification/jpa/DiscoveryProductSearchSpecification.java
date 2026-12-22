package com.grab.discovery.adapter.persistence.specification.jpa;

import com.grab.discovery.adapter.persistence.entity.DiscoveryProductEntity;
import com.grab.discovery.adapter.persistence.entity.DiscoveryProductVariantEntity;
import com.grab.discovery.adapter.persistence.entity.meta.DiscoveryProductEntity_;
import com.grab.discovery.adapter.persistence.entity.meta.DiscoveryProductVariantEntity_;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DiscoveryProductSearchSpecification {

    private static final String ACTIVE_STATUS = "ACTIVE";

    public Specification<DiscoveryProductEntity> visibleForSalesChannel(
            String salesChannelId,
            String keyword,
            String categoryId
    ) {
        return visibleForSalesChannel(salesChannelId, keyword, categoryId, null);
    }

    public Specification<DiscoveryProductEntity> visibleForSalesChannel(
            String salesChannelId,
            String keyword,
            String categoryId,
            String condition
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get(DiscoveryProductEntity_.SALES_CHANNEL_ID), salesChannelId));
            predicates.add(cb.isTrue(root.get(DiscoveryProductEntity_.PUBLISHED)));
            predicates.add(cb.isTrue(root.get(DiscoveryProductEntity_.CHANNEL_ENABLED)));
            predicates.add(cb.equal(root.get(DiscoveryProductEntity_.PRODUCT_STATUS), ACTIVE_STATUS));
            Subquery<Long> activeVariant = query.subquery(Long.class);
            Root<DiscoveryProductVariantEntity> variantRoot = activeVariant.from(DiscoveryProductVariantEntity.class);
            activeVariant.select(cb.literal(1L));
            activeVariant.where(
                    cb.equal(
                            variantRoot.get(DiscoveryProductVariantEntity_.DISCOVERY_PRODUCT)
                                    .get(DiscoveryProductEntity_.ID),
                            root.get(DiscoveryProductEntity_.ID)
                    ),
                    cb.equal(variantRoot.get(DiscoveryProductVariantEntity_.VARIANT_STATUS), ACTIVE_STATUS)
            );
            predicates.add(cb.exists(activeVariant));
            if (keyword != null && !keyword.isBlank()) {
                String escapedKeyword = escapeLike(keyword.toLowerCase(Locale.ROOT));
                String pattern = "%" + escapedKeyword + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get(DiscoveryProductEntity_.TITLE)), pattern, '\\'),
                        cb.like(cb.lower(root.get(DiscoveryProductEntity_.DESCRIPTION)), pattern, '\\')
                ));
            }
            if (categoryId != null) {
                predicates.add(cb.equal(root.get(DiscoveryProductEntity_.CATEGORY_ID), categoryId));
            }
            if (condition != null && !condition.isBlank()) {
                String normalizedCondition = condition.trim().toUpperCase(Locale.ROOT);
                predicates.add(cb.equal(root.get(DiscoveryProductEntity_.CONDITION), normalizedCondition));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
