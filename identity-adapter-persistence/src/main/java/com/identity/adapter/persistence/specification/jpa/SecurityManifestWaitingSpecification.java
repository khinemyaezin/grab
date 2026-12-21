package com.identity.adapter.persistence.specification.jpa;

import com.identity.adapter.persistence.entity.SecurityManifestRevisionEntity;
import com.identity.adapter.persistence.entity.meta.SecurityManifestRevisionEntity_;
import com.identity.application.model.read.WaitingSecurityManifestView;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import jakarta.persistence.criteria.CompoundSelection;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
public class SecurityManifestWaitingSpecification {
    private static final String WAITING_DEPENDENCY_STATUS = "WAITING_DEPENDENCY";

    private final EntityManager entityManager;

    public List<WaitingSecurityManifestView> findWaiting(int limit) {
        CriteriaBuilder builder = entityManager.getCriteriaBuilder();
        CriteriaQuery<WaitingSecurityManifestView> query = builder.createQuery(WaitingSecurityManifestView.class);
        Root<SecurityManifestRevisionEntity> revision = query.from(SecurityManifestRevisionEntity.class);
        CompoundSelection<WaitingSecurityManifestView> selection = builder.construct(
                WaitingSecurityManifestView.class,
                revision.get(SecurityManifestRevisionEntity_.MODULE_KEY),
                revision.get(SecurityManifestRevisionEntity_.REVISION)
        );
        Predicate waiting = builder.equal(
                revision.get(SecurityManifestRevisionEntity_.STATUS),
                WAITING_DEPENDENCY_STATUS
        );
        query.select(selection)
                .where(waiting)
                .orderBy(
                        builder.asc(revision.get(SecurityManifestRevisionEntity_.RECEIVED_AT)),
                        builder.asc(revision.get(SecurityManifestRevisionEntity_.ID))
                );
        TypedQuery<WaitingSecurityManifestView> typedQuery = entityManager.createQuery(query);
        typedQuery.setMaxResults(limit);
        return typedQuery.getResultList();
    }
}
