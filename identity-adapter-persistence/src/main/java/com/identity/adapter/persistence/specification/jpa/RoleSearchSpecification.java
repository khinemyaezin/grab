package com.identity.adapter.persistence.specification.jpa;

import com.identity.adapter.persistence.entity.AuthorityEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.valueobject.AccessScope;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class RoleSearchSpecification {

    private RoleSearchSpecification() {
    }

    public static Specification<RoleEntity> fromCriteria(RoleSearchCriteria criteria) {
        if (criteria == null) {
            return Specification.allOf(List.of());
        }
        List<Specification<RoleEntity>> specifications = new ArrayList<>();
        if (criteria.query() != null && !criteria.query().isBlank()) {
            specifications.add(matchesQuery(criteria.query()));
        }
        if (criteria.code() != null && !criteria.code().isBlank()) {
            specifications.add(hasCode(criteria.code()));
        }
        if (criteria.kind() != null) {
            specifications.add(hasKind(criteria.kind()));
        }
        if (criteria.active() != null) {
            specifications.add(isActive(criteria.active()));
        }
        if (criteria.assignable() != null) {
            specifications.add(isAssignable(criteria.assignable()));
        }
        if (criteria.authorityCode() != null && !criteria.authorityCode().isBlank()) {
            specifications.add(hasAuthorityCode(criteria.authorityCode()));
        }
        AccessScope scope = criteria.scope();
        if (scope != null) {
            specifications.add(forScope(scope, criteria.includeUnscoped()));
        }
        return Specification.allOf(specifications);
    }

    public static Specification<RoleEntity> forScope(AccessScope scope, boolean includeUnscoped) {
        String scopeKey = scope.key().value();
        String scopeId = scope.scopeId();
        return (root, criteriaQuery, cb) -> {
            Predicate matchesScopeKey = cb.equal(root.get("scopeKey"), scopeKey);
            Predicate matchesScopeId = cb.equal(root.get("scopeId"), scopeId);
            Predicate exactScope = cb.and(matchesScopeKey, matchesScopeId);
            if (!includeUnscoped) {
                return exactScope;
            }
            Predicate unscoped = cb.isNull(root.get("scopeKey"));
            return cb.or(unscoped, exactScope);
        };
    }

    public static Specification<RoleEntity> matchesQuery(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String pattern = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, criteriaQuery, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern, '\\'),
                cb.like(cb.lower(root.get("code")), pattern, '\\')
        );
    }

    public static Specification<RoleEntity> hasCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().toLowerCase(Locale.ROOT);
        return (root, criteriaQuery, cb) -> cb.equal(cb.lower(root.get("code")), normalized);
    }

    public static Specification<RoleEntity> hasKind(RoleKind kind) {
        if (kind == null) {
            return null;
        }
        return (root, criteriaQuery, cb) -> cb.equal(root.get("kind"), kind);
    }

    public static Specification<RoleEntity> isActive(Boolean active) {
        if (active == null) {
            return null;
        }
        return (root, criteriaQuery, cb) -> cb.equal(root.get("active"), active);
    }

    public static Specification<RoleEntity> isAssignable(Boolean assignable) {
        if (assignable == null) {
            return null;
        }
        return (root, criteriaQuery, cb) -> cb.equal(root.get("assignable"), assignable);
    }

    public static Specification<RoleEntity> hasAuthorityCode(String authorityCode) {
        if (authorityCode == null || authorityCode.isBlank()) {
            return null;
        }
        String normalized = authorityCode.trim().toLowerCase(Locale.ROOT);
        return (root, criteriaQuery, cb) -> {
            Subquery<Long> subquery = criteriaQuery.subquery(Long.class);
            Root<RoleEntity> subRoot = subquery.from(RoleEntity.class);
            Join<RoleEntity, AuthorityEntity> authority = subRoot.join("authorities");
            subquery.select(cb.literal(1L)).where(
                    cb.equal(subRoot.get("id"), root.get("id")),
                    cb.equal(cb.lower(authority.get("code")), normalized)
            );
            return cb.exists(subquery);
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
