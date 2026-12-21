package com.saleschannel.adapter.persistence.specification;

import com.saleschannel.adapter.persistence.entity.SalesChannelEntity;
import com.saleschannel.adapter.persistence.entity.meta.SalesChannelEntity_;
import com.saleschannel.application.model.read.SalesChannelQueryCriteria;
import com.saleschannel.application.model.read.SalesChannelView;
import com.saleschannel.domain.enums.ChannelType;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CompoundSelection;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class SalesChannelQuerySpecification {
    private static final Map<String, String> SORT_FIELDS = Map.of(
            SalesChannelEntity_.NAME, SalesChannelEntity_.NAME,
            SalesChannelEntity_.TYPE, SalesChannelEntity_.TYPE,
            SalesChannelEntity_.OWNER, SalesChannelEntity_.OWNER,
            SalesChannelEntity_.STATUS, SalesChannelEntity_.STATUS,
            SalesChannelEntity_.CREATED_AT, SalesChannelEntity_.CREATED_AT,
            SalesChannelEntity_.UPDATED_AT, SalesChannelEntity_.UPDATED_AT
    );

    private final EntityManager entityManager;

    public SalesChannelQuerySpecification(EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public Page<SalesChannelView> list(SalesChannelQueryCriteria criteria, Pageable pageable) {
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();

        long total = countMatches(cb, criteria);
        if (total == 0) {
            return Page.empty(pageable);
        }

        CriteriaQuery<SalesChannelView> dataQuery = cb.createQuery(SalesChannelView.class);
        Root<SalesChannelEntity> channel = dataQuery.from(SalesChannelEntity.class);
        dataQuery.select(selectView(cb, channel));
        dataQuery.where(toPredicates(cb, channel, criteria).toArray(new Predicate[0]));
        applySort(cb, dataQuery, channel, pageable.getSort());

        TypedQuery<SalesChannelView> typedQuery = entityManager.createQuery(dataQuery);
        if (pageable.isPaged()) {
            typedQuery.setFirstResult(Math.toIntExact(pageable.getOffset()));
            typedQuery.setMaxResults(pageable.getPageSize());
        }

        List<SalesChannelView> content = typedQuery.getResultList();
        return new PageImpl<>(content, pageable, total);
    }

    public Optional<SalesChannelView> findById(String id) {
        if (!StringUtils.hasLength(id)) {
            return Optional.empty();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<SalesChannelView> dataQuery = cb.createQuery(SalesChannelView.class);
        Root<SalesChannelEntity> channel = dataQuery.from(SalesChannelEntity.class);
        dataQuery.select(selectView(cb, channel));
        dataQuery.where(cb.equal(channel.get(SalesChannelEntity_.UUID), id));
        List<SalesChannelView> results = entityManager.createQuery(dataQuery)
                .setMaxResults(1)
                .getResultList();
        return results.stream().findFirst();
    }

    public Optional<SalesChannelView> findWebsiteByMerchantId(String merchantId) {
        if (!StringUtils.hasLength(merchantId)) {
            return Optional.empty();
        }
        CriteriaBuilder cb = entityManager.getCriteriaBuilder();
        CriteriaQuery<SalesChannelView> dataQuery = cb.createQuery(SalesChannelView.class);
        Root<SalesChannelEntity> channel = dataQuery.from(SalesChannelEntity.class);
        dataQuery.select(selectView(cb, channel));
        Predicate isWebsite = cb.equal(channel.get(SalesChannelEntity_.TYPE), ChannelType.WEBSITE);
        Predicate matchesMerchant = cb.equal(channel.get(SalesChannelEntity_.MERCHANT_ID), merchantId);
        dataQuery.where(cb.and(isWebsite, matchesMerchant));
        TypedQuery<SalesChannelView> typedQuery = entityManager.createQuery(dataQuery);
        typedQuery.setMaxResults(1);
        List<SalesChannelView> results = typedQuery.getResultList();
        return results.stream().findFirst();
    }

    private CompoundSelection<SalesChannelView> selectView(
            CriteriaBuilder cb,
            Root<SalesChannelEntity> channel
    ) {
        return cb.construct(
                SalesChannelView.class,
                channel.get(SalesChannelEntity_.UUID),
                channel.get(SalesChannelEntity_.NAME),
                channel.get(SalesChannelEntity_.TYPE),
                channel.get(SalesChannelEntity_.OWNER),
                channel.get(SalesChannelEntity_.MERCHANT_ID),
                channel.get(SalesChannelEntity_.STATUS),
                channel.get(SalesChannelEntity_.CREATED_AT),
                channel.get(SalesChannelEntity_.UPDATED_AT),
                channel.get(SalesChannelEntity_.VERSION)
        );
    }

    private long countMatches(CriteriaBuilder cb, SalesChannelQueryCriteria criteria) {
        CriteriaQuery<Long> countQuery = cb.createQuery(Long.class);
        Root<SalesChannelEntity> countRoot = countQuery.from(SalesChannelEntity.class);
        countQuery.select(cb.count(countRoot));
        countQuery.where(toPredicates(cb, countRoot, criteria).toArray(new Predicate[0]));
        return entityManager.createQuery(countQuery).getSingleResult();
    }

    private void applySort(
            CriteriaBuilder cb,
            CriteriaQuery<?> query,
            Root<SalesChannelEntity> channel,
            Sort sort
    ) {
        List<Order> orders = new ArrayList<>();
        if (sort != null && sort.isSorted()) {
            for (Sort.Order order : sort) {
                String attribute = SORT_FIELDS.get(order.getProperty());
                if (attribute == null) {
                    continue;
                }
                Path<Object> path = channel.get(attribute);
                orders.add(order.isAscending() ? cb.asc(path) : cb.desc(path));
            }
        }
        if (orders.isEmpty()) {
            orders.add(cb.asc(channel.get(SalesChannelEntity_.TYPE)));
            orders.add(cb.asc(channel.get(SalesChannelEntity_.CREATED_AT)));
        }
        query.orderBy(orders);
    }

    private List<Predicate> toPredicates(
            CriteriaBuilder cb,
            Root<SalesChannelEntity> channel,
            SalesChannelQueryCriteria criteria
    ) {
        List<Predicate> predicates = new ArrayList<>();
        Predicate marketplace = cb.equal(channel.get(SalesChannelEntity_.TYPE), ChannelType.MARKETPLACE);
        if (StringUtils.hasLength(criteria.merchantId())) {
            Predicate website = cb.and(
                    cb.equal(channel.get(SalesChannelEntity_.TYPE), ChannelType.WEBSITE),
                    cb.equal(channel.get(SalesChannelEntity_.MERCHANT_ID), criteria.merchantId())
            );
            predicates.add(cb.or(marketplace, website));
            return predicates;
        }
        predicates.add(marketplace);
        return predicates;
    }
}
