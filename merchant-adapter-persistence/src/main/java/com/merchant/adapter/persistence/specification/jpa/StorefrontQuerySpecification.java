package com.merchant.adapter.persistence.specification.jpa;

import com.merchant.adapter.persistence.entity.StorefrontChannelBrandEntity;
import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.adapter.persistence.entity.meta.StorefrontChannelBrandEntity_;
import com.merchant.adapter.persistence.entity.meta.StorefrontEntity_;
import com.merchant.application.model.read.StorefrontQueryCriteria;
import com.merchant.application.model.read.StorefrontView;
import jakarta.persistence.EntityManager;
import jakarta.persistence.criteria.CompoundSelection;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StorefrontQuerySpecification {
    private final EntityManager entityManager;

    public StorefrontQuerySpecification(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Optional<StorefrontView> findById(String storefrontId) {
        if (!StringUtils.hasLength(storefrontId)) {
            return Optional.empty();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<StorefrontView> query = cb.createQuery(StorefrontView.class);
        Root<StorefrontEntity> storefront = query.from(StorefrontEntity.class);
        Join<StorefrontEntity, StorefrontChannelBrandEntity> brand =
                storefront.join(StorefrontEntity_.CHANNEL_BRAND, JoinType.LEFT);
        query.select(selectView(cb, storefront, brand));
        query.where(cb.equal(storefront.get(StorefrontEntity_.UUID), storefrontId));
        List<StorefrontView> results = entityManager.createQuery(query).setMaxResults(1).getResultList();
        return results.stream().findFirst();
    }

    public List<StorefrontView> list(StorefrontQueryCriteria criteria) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<StorefrontView> query = cb.createQuery(StorefrontView.class);
        Root<StorefrontEntity> storefront = query.from(StorefrontEntity.class);
        Join<StorefrontEntity, StorefrontChannelBrandEntity> brand =
                storefront.join(StorefrontEntity_.CHANNEL_BRAND, JoinType.LEFT);

        query.select(selectView(cb, storefront, brand));
        query.where(toPredicates(cb, storefront, criteria).toArray(new Predicate[0]));
        query.orderBy(cb.desc(storefront.get(StorefrontEntity_.CREATED_AT)));
        return entityManager.createQuery(query).getResultList();
    }

    private CompoundSelection<StorefrontView> selectView(
            CriteriaBuilder cb,
            Root<StorefrontEntity> storefront,
            Join<StorefrontEntity, StorefrontChannelBrandEntity> brand
    ) {
        return cb.construct(
                StorefrontView.class,
                storefront.get(StorefrontEntity_.UUID),
                storefront.get(StorefrontEntity_.MERCHANT_ID),
                brand.get(StorefrontChannelBrandEntity_.SALES_CHANNEL_ID),
                storefront.get(StorefrontEntity_.NAME),
                storefront.get(StorefrontEntity_.SLUG),
                storefront.get(StorefrontEntity_.STATUS),
                storefront.get(StorefrontEntity_.LIFECYCLE_REASON),
                storefront.get(StorefrontEntity_.CREATED_AT),
                storefront.get(StorefrontEntity_.UPDATED_AT),
                storefront.get(StorefrontEntity_.VERSION)
        );
    }

    private List<Predicate> toPredicates(
            CriteriaBuilder cb,
            Root<StorefrontEntity> storefront,
            StorefrontQueryCriteria criteria
    ) {
        List<Predicate> predicates = new ArrayList<>();
        if (StringUtils.hasLength(criteria.merchantId())) {
            predicates.add(cb.equal(storefront.get(StorefrontEntity_.MERCHANT_ID), criteria.merchantId()));
        }
        return predicates;
    }
}
