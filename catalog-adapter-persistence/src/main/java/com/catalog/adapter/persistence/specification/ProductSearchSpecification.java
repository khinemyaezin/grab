package com.catalog.adapter.persistence.specification;

import com.catalog.domain.exception.CatalogDomainError;
import com.catalog.domain.exception.CatalogDomainValidationException;
import com.catalog.domain.valueobject.ProductStatus;
import com.catalog.adapter.persistence.entity.CatalogMerchantAvailabilityEntity;
import com.catalog.adapter.persistence.entity.MediaEntity;
import com.catalog.adapter.persistence.entity.ProductEntity;
import com.catalog.adapter.persistence.entity.ProductPublicationEntity;
import com.catalog.adapter.persistence.entity.ProductVariantEntity;
import com.catalog.adapter.persistence.entity.meta.CatalogMerchantAvailabilityEntity_;
import com.catalog.adapter.persistence.entity.meta.MediaEntity_;
import com.catalog.adapter.persistence.entity.meta.ProductEntity_;
import com.catalog.adapter.persistence.entity.meta.ProductPublicationEntity_;
import com.catalog.adapter.persistence.entity.meta.ProductVariantEntity_;
import com.catalog.application.model.read.ProductSearchCriteria;
import com.catalog.application.model.read.ProductHeroMediaView;
import com.catalog.application.model.read.ProductPublicationView;
import com.catalog.application.model.read.ProductVariantRefView;
import com.catalog.application.model.read.ProductView;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.CollectionUtils;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ProductSearchSpecification {
    private static final Map<String, String> SORT_FIELDS = Map.of(
            ProductEntity_.NAME, ProductEntity_.NAME,
            ProductEntity_.STATUS, ProductEntity_.STATUS,
            ProductEntity_.SLUG, ProductEntity_.SLUG,
            ProductEntity_.FEATURED, ProductEntity_.FEATURED,
            ProductEntity_.CREATED_AT, ProductEntity_.CREATED_AT,
            ProductEntity_.UPDATED_AT, ProductEntity_.UPDATED_AT
    );

    private final EntityManager entityManager;

    public ProductSearchSpecification(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Optional<ProductView> findById(String productId) {
        if (!StringUtils.hasLength(productId)) {
            return Optional.empty();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<ProductView> dataQuery = cb.createQuery(ProductView.class);
        Root<ProductEntity> product = dataQuery.from(ProductEntity.class);
        dataQuery.select(cb.construct(
                ProductView.class,
                product.get(ProductEntity_.UUID),
                product.get(ProductEntity_.NAME),
                product.get(ProductEntity_.STATUS),
                product.get(ProductEntity_.SLUG),
                product.get(ProductEntity_.CATEGORY_ENTITY),
                product.get(ProductEntity_.MERCHANT_ID),
                product.get(ProductEntity_.FEATURED),
                product.get(ProductEntity_.LISTING_CONDITION),
                product.get(ProductEntity_.CONDITION_NOTE)
        ));
        dataQuery.where(cb.equal(product.get(ProductEntity_.UUID), productId));
        List<ProductView> results = entityManager.createQuery(dataQuery).setMaxResults(1).getResultList();
        return results.stream().findFirst();
    }

    public Optional<ProductView> findByIdAndMerchantId(String productId, String merchantId) {
        if (!StringUtils.hasLength(productId) || !StringUtils.hasLength(merchantId)) {
            return Optional.empty();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<ProductView> dataQuery = cb.createQuery(ProductView.class);
        Root<ProductEntity> product = dataQuery.from(ProductEntity.class);
        dataQuery.select(cb.construct(
                ProductView.class,
                product.get(ProductEntity_.UUID),
                product.get(ProductEntity_.NAME),
                product.get(ProductEntity_.STATUS),
                product.get(ProductEntity_.SLUG),
                product.get(ProductEntity_.CATEGORY_ENTITY),
                product.get(ProductEntity_.MERCHANT_ID),
                product.get(ProductEntity_.FEATURED),
                product.get(ProductEntity_.LISTING_CONDITION),
                product.get(ProductEntity_.CONDITION_NOTE)
        ));
        dataQuery.where(
                cb.equal(product.get(ProductEntity_.UUID), productId),
                cb.equal(product.get(ProductEntity_.MERCHANT_ID), merchantId)
        );
        List<ProductView> results = entityManager.createQuery(dataQuery).setMaxResults(1).getResultList();
        return results.stream().findFirst();
    }

    public Page<ProductView> search(ProductSearchCriteria criteria, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        long total = countMatches(cb, criteria);
        if (total == 0) {
            return Page.empty(pageable);
        }

        CriteriaQuery<ProductView> dataQuery = cb.createQuery(ProductView.class);
        Root<ProductEntity> product = dataQuery.from(ProductEntity.class);

        dataQuery.select(cb.construct(
                ProductView.class,
                product.get(ProductEntity_.UUID),
                product.get(ProductEntity_.NAME),
                product.get(ProductEntity_.STATUS),
                product.get(ProductEntity_.SLUG),
                product.get(ProductEntity_.CATEGORY_ENTITY),
                product.get(ProductEntity_.MERCHANT_ID),
                product.get(ProductEntity_.FEATURED),
                product.get(ProductEntity_.LISTING_CONDITION),
                product.get(ProductEntity_.CONDITION_NOTE)
        ));
        dataQuery.where(toPredicates(cb, dataQuery, product, criteria).toArray(new Predicate[0]));
        List<Order> orders = new ArrayList<>();
        if (pageable.getSort() != null && pageable.getSort().isSorted()) {
            for (Sort.Order order : pageable.getSort()) {
                String attribute = SORT_FIELDS.get(order.getProperty());
                if (attribute == null) {
                    continue;
                }
                orders.add(order.isAscending()
                        ? cb.asc(product.get(attribute))
                        : cb.desc(product.get(attribute)));
            }
        }
        if (orders.isEmpty()) {
            orders.add(cb.desc(product.get(ProductEntity_.UPDATED_AT)));
        }
        dataQuery.orderBy(orders);

        TypedQuery<ProductView> typedQuery = entityManager.createQuery(dataQuery);
        if (pageable.isPaged()) {
            typedQuery.setFirstResult(Math.toIntExact(pageable.getOffset()));
            typedQuery.setMaxResults(pageable.getPageSize());
        }

        List<ProductView> content = typedQuery.getResultList();
        return new PageImpl<>(content, pageable, total);
    }

    public List<ProductHeroMediaView> findHeroMediasByProductIds(Collection<String> productIds) {
        if (CollectionUtils.isEmpty(productIds)) {
            return List.of();
        }

        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<ProductHeroMediaView> query = cb.createQuery(ProductHeroMediaView.class);
        Root<ProductEntity> product = query.from(ProductEntity.class);
        Join<ProductEntity, MediaEntity> media = product.join(ProductEntity_.MEDIA_ENTITIES);

        query.select(cb.construct(
                ProductHeroMediaView.class,
                product.get(ProductEntity_.UUID),
                media.get(MediaEntity_.UUID),
                cb.coalesce(media.get(MediaEntity_.STORAGE_KEY), media.get(MediaEntity_.PATH)),
                cb.coalesce(media.get(MediaEntity_.CONTENT_TYPE), media.get(MediaEntity_.TYPE)),
                media.get(MediaEntity_.RANK)
        ));
        Subquery<Integer> minRankSubquery = query.subquery(Integer.class);
        Root<ProductEntity> minProduct = minRankSubquery.from(ProductEntity.class);
        Join<ProductEntity, MediaEntity> minMedia = minProduct.join(ProductEntity_.MEDIA_ENTITIES);
        minRankSubquery.select(cb.min(minMedia.get(MediaEntity_.RANK)));
        minRankSubquery.where(cb.equal(minProduct.get(ProductEntity_.ID), product.get(ProductEntity_.ID)));

        query.where(
                product.get(ProductEntity_.UUID).in(productIds),
                cb.equal(media.get(MediaEntity_.RANK), minRankSubquery)
        );

        return entityManager.createQuery(query).getResultList();
    }

    public List<ProductVariantRefView> findActiveVariantsByProductIds(Collection<String> productIds) {
        if (CollectionUtils.isEmpty(productIds)) {
            return List.of();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<ProductVariantRefView> query = cb.createQuery(ProductVariantRefView.class);
        Root<ProductVariantEntity> variant = query.from(ProductVariantEntity.class);
        Join<ProductVariantEntity, ProductEntity> product = variant.join(ProductVariantEntity_.PRODUCT);
        query.select(cb.construct(
                ProductVariantRefView.class,
                product.get(ProductEntity_.UUID),
                variant.get(ProductVariantEntity_.UUID),
                variant.get(ProductVariantEntity_.SKU)
        ));
        query.where(
                product.get(ProductEntity_.UUID).in(productIds),
                cb.equal(variant.get(ProductVariantEntity_.STATUS), "ACTIVE")
        );
        return entityManager.createQuery(query).getResultList();
    }

    public List<ProductPublicationView> findPublicationsByProductIds(Collection<String> productIds) {
        if (CollectionUtils.isEmpty(productIds)) {
            return List.of();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<ProductPublicationView> query = cb.createQuery(ProductPublicationView.class);
        Root<ProductPublicationEntity> publication = query.from(ProductPublicationEntity.class);
        Root<ProductVariantEntity> variant = query.from(ProductVariantEntity.class);
        Root<ProductEntity> product = query.from(ProductEntity.class);
        query.select(cb.construct(
                ProductPublicationView.class,
                product.get(ProductEntity_.UUID),
                variant.get(ProductVariantEntity_.UUID),
                publication.get(ProductPublicationEntity_.SALES_CHANNEL_ID)
        ));
        query.where(
                cb.equal(variant.get(ProductVariantEntity_.ID), publication.get(ProductPublicationEntity_.VARIANT_ID)),
                cb.equal(variant.get(ProductVariantEntity_.PRODUCT), product),
                product.get(ProductEntity_.UUID).in(productIds)
        );
        return entityManager.createQuery(query).getResultList();
    }

    private long countMatches(CriteriaBuilder cb, ProductSearchCriteria criteria) {
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<ProductEntity> product = countQuery.from(ProductEntity.class);

        countQuery.select(cb.count(product));
        countQuery.where(toPredicates(cb, countQuery, product, criteria).toArray(new Predicate[0]));

        return entityManager.createQuery(countQuery).getSingleResult();
    }

    private List<Predicate> toPredicates(
            CriteriaBuilder cb,
            CriteriaQuery<?> query,
            Root<ProductEntity> product,
            ProductSearchCriteria criteria
    ) {
        List<Predicate> predicates = new ArrayList<>();

        if (StringUtils.hasLength(criteria.merchantId())) {
            predicates.add(cb.equal(product.get(ProductEntity_.MERCHANT_ID), criteria.merchantId()));
        }

        if (criteria.storefrontVisible()) {
            predicates.add(cb.equal(product.get(ProductEntity_.STATUS), ProductStatus.ACTIVE));
            predicates.add(hasActiveMerchant(cb, query, product));
            predicates.add(hasVariantWithStatus(cb, query, product, "ACTIVE"));
        }

        if (StringUtils.hasLength(criteria.salesChannelId())) {
            predicates.add(isPublishedToChannel(cb, query, product, criteria.salesChannelId()));
        }

        if (criteria.featured() != null) {
            predicates.add(cb.equal(product.get(ProductEntity_.FEATURED), criteria.featured()));
        }

        if (StringUtils.hasLength(criteria.condition())) {
            predicates.add(cb.equal(
                    product.get(ProductEntity_.LISTING_CONDITION),
                    criteria.condition().toUpperCase()
            ));
        }

        if (StringUtils.hasLength(criteria.query())) {
            String pattern = "%" + criteria.query().toLowerCase() + "%";
            predicates.add(cb.or(
                    cb.like(cb.lower(product.get(ProductEntity_.NAME)), pattern),
                    hasVariantSkuLike(cb, query, product, pattern)
            ));
        }

        if (StringUtils.hasLength(criteria.categoryId())) {
            predicates.add(cb.equal(product.get(ProductEntity_.CATEGORY_ENTITY), criteria.categoryId()));
        }

        if (StringUtils.hasLength(criteria.productStatus())) {
            ProductStatus parsedStatus = parseProductStatus(criteria.productStatus());
            predicates.add(cb.equal(product.get(ProductEntity_.STATUS), parsedStatus));
        }

        if (StringUtils.hasLength(criteria.variantStatus())) {
            predicates.add(hasVariantWithStatus(cb, query, product, criteria.variantStatus()));
        }

        return predicates;
    }

    private ProductStatus parseProductStatus(String rawStatus) {
        String normalized = rawStatus.trim().toUpperCase();
        try {
            return ProductStatus.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new CatalogDomainValidationException(
                    new CatalogDomainError.InvalidProductStatusFilter(rawStatus),
                    "Invalid product status filter: " + rawStatus
            );
        }
    }

    private Predicate hasVariantSkuLike(
            CriteriaBuilder cb,
            CriteriaQuery<?> query,
            Root<ProductEntity> product,
            String pattern
    ) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<ProductVariantEntity> variant = subquery.from(ProductVariantEntity.class);
        subquery.select(cb.literal(1));
        subquery.where(
                cb.equal(variant.get(ProductVariantEntity_.PRODUCT), product),
                cb.like(cb.lower(variant.get(ProductVariantEntity_.SKU)), pattern)
        );
        return cb.exists(subquery);
    }

    private Predicate hasVariantWithStatus(
            CriteriaBuilder cb,
            CriteriaQuery<?> query,
            Root<ProductEntity> product,
            String variantStatus
    ) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<ProductVariantEntity> variant = subquery.from(ProductVariantEntity.class);
        subquery.select(cb.literal(1));
        subquery.where(
                cb.equal(variant.get(ProductVariantEntity_.PRODUCT), product),
                cb.equal(variant.get(ProductVariantEntity_.STATUS), variantStatus)
        );
        return cb.exists(subquery);
    }

    private Predicate hasActiveMerchant(
            CriteriaBuilder cb,
            CriteriaQuery<?> query,
            Root<ProductEntity> product
    ) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<CatalogMerchantAvailabilityEntity> availability = subquery.from(CatalogMerchantAvailabilityEntity.class);
        subquery.select(cb.literal(1));
        subquery.where(
                cb.equal(availability.get(CatalogMerchantAvailabilityEntity_.MERCHANT_ID),
                        product.get(ProductEntity_.MERCHANT_ID)),
                cb.equal(availability.get(CatalogMerchantAvailabilityEntity_.STATUS), "ACTIVE")
        );
        return cb.exists(subquery);
    }

    private Predicate isPublishedToChannel(
            CriteriaBuilder cb,
            CriteriaQuery<?> query,
            Root<ProductEntity> product,
            String salesChannelId
    ) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<ProductPublicationEntity> publication = subquery.from(ProductPublicationEntity.class);
        Root<ProductVariantEntity> variant = subquery.from(ProductVariantEntity.class);
        subquery.select(cb.literal(1));
        subquery.where(
                cb.equal(publication.get(ProductPublicationEntity_.VARIANT_ID), variant.get(ProductVariantEntity_.ID)),
                cb.equal(variant.get(ProductVariantEntity_.PRODUCT), product),
                cb.equal(publication.get(ProductPublicationEntity_.SALES_CHANNEL_ID), salesChannelId)
        );
        return cb.exists(subquery);
    }
}
