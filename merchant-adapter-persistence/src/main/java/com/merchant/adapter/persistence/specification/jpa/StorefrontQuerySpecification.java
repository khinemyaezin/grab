package com.merchant.adapter.persistence.specification.jpa;

import com.merchant.adapter.persistence.entity.MerchantAccountEntity;
import com.merchant.adapter.persistence.entity.StorefrontChannelBrandEntity;
import com.merchant.adapter.persistence.entity.StorefrontEntity;
import com.merchant.adapter.persistence.entity.StorefrontSlugCooldownEntity;
import com.merchant.adapter.persistence.entity.meta.MerchantAccountEntity_;
import com.merchant.adapter.persistence.entity.meta.StorefrontChannelBrandEntity_;
import com.merchant.adapter.persistence.entity.meta.StorefrontEntity_;
import com.merchant.adapter.persistence.entity.meta.StorefrontSlugCooldownEntity_;
import com.merchant.application.model.read.PublicStorefrontView;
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

import java.time.Instant;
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
        return entityManager.createQuery(query).setMaxResults(1).getResultList().stream().findFirst();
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

    public Optional<PublicStorefrontView> findPublicBySlug(String normalizedSlug, Instant now) {
        if (!StringUtils.hasLength(normalizedSlug)) {
            return Optional.empty();
        }
        Optional<PublicStorefrontView> direct = queryPublic(StorefrontEntity_.SLUG, normalizedSlug, false);
        if (direct.isPresent()) {
            return direct;
        }
        return findActiveCooldownStorefrontUuid(normalizedSlug, now)
                .flatMap(storefrontUuid -> queryPublic(StorefrontEntity_.UUID, storefrontUuid, true));
    }

    private Optional<PublicStorefrontView> queryPublic(String attribute, String value, boolean redirected) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<PublicStorefrontView> query = cb.createQuery(PublicStorefrontView.class);
        Root<StorefrontEntity> storefront = query.from(StorefrontEntity.class);
        Root<MerchantAccountEntity> merchant = query.from(MerchantAccountEntity.class);
        Join<StorefrontEntity, StorefrontChannelBrandEntity> brand =
                storefront.join(StorefrontEntity_.CHANNEL_BRAND, JoinType.LEFT);
        query.select(selectPublicView(cb, storefront, merchant, brand, redirected));
        query.where(
                cb.equal(storefront.get(attribute), value),
                cb.equal(storefront.get(StorefrontEntity_.MERCHANT_ID), merchant.get(MerchantAccountEntity_.UUID))
        );
        return entityManager.createQuery(query).setMaxResults(1).getResultList().stream().findFirst();
    }

    private Optional<String> findActiveCooldownStorefrontUuid(String slug, Instant now) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<String> query = cb.createQuery(String.class);
        Root<StorefrontSlugCooldownEntity> cooldown = query.from(StorefrontSlugCooldownEntity.class);
        query.select(cooldown.get(StorefrontSlugCooldownEntity_.STOREFRONT_UUID));
        query.where(
                cb.equal(cooldown.get(StorefrontSlugCooldownEntity_.SLUG), slug),
                cb.greaterThan(cooldown.get(StorefrontSlugCooldownEntity_.EXPIRES_AT), now)
        );
        return entityManager.createQuery(query).setMaxResults(1).getResultList().stream().findFirst();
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
                storefront.get(StorefrontEntity_.BIO),
                storefront.get(StorefrontEntity_.LOGO_STORAGE_KEY),
                storefront.get(StorefrontEntity_.LOGO_URL),
                storefront.get(StorefrontEntity_.BANNER_STORAGE_KEY),
                storefront.get(StorefrontEntity_.BANNER_URL),
                storefront.get(StorefrontEntity_.STATUS),
                storefront.get(StorefrontEntity_.DEFAULT_STOREFRONT),
                storefront.get(StorefrontEntity_.LIFECYCLE_REASON),
                storefront.get(StorefrontEntity_.CREATED_AT),
                storefront.get(StorefrontEntity_.UPDATED_AT),
                storefront.get(StorefrontEntity_.VERSION)
        );
    }

    private CompoundSelection<PublicStorefrontView> selectPublicView(
            CriteriaBuilder cb,
            Root<StorefrontEntity> storefront,
            Root<MerchantAccountEntity> merchant,
            Join<StorefrontEntity, StorefrontChannelBrandEntity> brand,
            boolean redirected
    ) {
        return cb.construct(
                PublicStorefrontView.class,
                storefront.get(StorefrontEntity_.UUID),
                storefront.get(StorefrontEntity_.MERCHANT_ID),
                merchant.get(MerchantAccountEntity_.STATUS),
                merchant.get(MerchantAccountEntity_.TYPE),
                brand.get(StorefrontChannelBrandEntity_.SALES_CHANNEL_ID),
                storefront.get(StorefrontEntity_.SLUG),
                storefront.get(StorefrontEntity_.NAME),
                storefront.get(StorefrontEntity_.BIO),
                storefront.get(StorefrontEntity_.LOGO_URL),
                storefront.get(StorefrontEntity_.BANNER_URL),
                storefront.get(StorefrontEntity_.STATUS),
                cb.literal(redirected)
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
