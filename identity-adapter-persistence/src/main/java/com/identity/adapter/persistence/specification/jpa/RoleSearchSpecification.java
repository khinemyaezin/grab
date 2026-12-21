package com.identity.adapter.persistence.specification.jpa;

import com.identity.adapter.persistence.entity.AuthorityEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.entity.meta.AuthorityEntity_;
import com.identity.adapter.persistence.entity.meta.RoleEntity_;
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
import java.util.Set;
import java.util.stream.Collectors;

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
            specifications.add(forScope(scope, criteria.includeUnscoped(), criteria.allowedUnscopedSystemRoleCodes()));
        }
        return Specification.allOf(specifications);
    }

    public static Specification<RoleEntity> forScope(AccessScope scope, boolean includeUnscoped) {
        return forScope(scope, includeUnscoped, null);
    }

    public static Specification<RoleEntity> forScope(
            AccessScope scope,
            boolean includeUnscoped,
            Set<String> allowedUnscopedSystemRoleCodes
    ) {
        String scopeKey = scope.key().value();
        String scopeId = scope.scopeId();
        return (root, criteriaQuery, cb) -> {
            Predicate matchesScopeKey = cb.equal(root.get(RoleEntity_.SCOPE_KEY), scopeKey);
            Predicate matchesScopeId = cb.equal(root.get(RoleEntity_.SCOPE_ID), scopeId);
            Predicate exactScope = cb.and(matchesScopeKey, matchesScopeId);
            if (!includeUnscoped) {
                return exactScope;
            }
            if (allowedUnscopedSystemRoleCodes == null) {
                Predicate unscoped = cb.isNull(root.get(RoleEntity_.SCOPE_KEY));
                return cb.or(unscoped, exactScope);
            }
            Set<String> normalizedCodes = allowedUnscopedSystemRoleCodes.stream()
                    .filter(code -> code != null && !code.isBlank())
                    .map(code -> code.trim().toUpperCase(Locale.ROOT))
                    .collect(Collectors.toUnmodifiableSet());
            Predicate scopedCustom = cb.and(exactScope, cb.equal(root.get(RoleEntity_.KIND), RoleKind.CUSTOM));
            if (normalizedCodes.isEmpty()) {
                return scopedCustom;
            }
            Predicate unscopedSystem = cb.and(
                    cb.isNull(root.get(RoleEntity_.SCOPE_KEY)),
                    cb.equal(root.get(RoleEntity_.KIND), RoleKind.SYSTEM),
                    cb.upper(root.get(RoleEntity_.CODE)).in(normalizedCodes)
            );
            return cb.or(scopedCustom, unscopedSystem);
        };
    }

    public static Specification<RoleEntity> matchesQuery(String query) {
        if (query == null || query.isBlank()) {
            return null;
        }
        String pattern = "%" + escapeLike(query.trim().toLowerCase(Locale.ROOT)) + "%";
        return (root, criteriaQuery, cb) -> cb.or(
                cb.like(cb.lower(root.get(RoleEntity_.NAME)), pattern, '\\'),
                cb.like(cb.lower(root.get(RoleEntity_.CODE)), pattern, '\\')
        );
    }

    public static Specification<RoleEntity> hasCode(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String normalized = code.trim().toLowerCase(Locale.ROOT);
        return (root, criteriaQuery, cb) -> cb.equal(cb.lower(root.get(RoleEntity_.CODE)), normalized);
    }

    public static Specification<RoleEntity> hasKind(RoleKind kind) {
        if (kind == null) {
            return null;
        }
        return (root, criteriaQuery, cb) -> cb.equal(root.get(RoleEntity_.KIND), kind);
    }

    public static Specification<RoleEntity> isActive(Boolean active) {
        if (active == null) {
            return null;
        }
        return (root, criteriaQuery, cb) -> cb.equal(root.get(RoleEntity_.ACTIVE), active);
    }

    public static Specification<RoleEntity> isAssignable(Boolean assignable) {
        if (assignable == null) {
            return null;
        }
        return (root, criteriaQuery, cb) -> cb.equal(root.get(RoleEntity_.ASSIGNABLE), assignable);
    }

    public static Specification<RoleEntity> hasAuthorityCode(String authorityCode) {
        if (authorityCode == null || authorityCode.isBlank()) {
            return null;
        }
        String normalized = authorityCode.trim().toLowerCase(Locale.ROOT);
        return (root, criteriaQuery, cb) -> {
            Subquery<Long> subquery = criteriaQuery.subquery(Long.class);
            Root<RoleEntity> subRoot = subquery.from(RoleEntity.class);
            Join<RoleEntity, AuthorityEntity> authority = subRoot.join(RoleEntity_.AUTHORITIES);
            subquery.select(cb.literal(1L)).where(
                    cb.equal(subRoot.get(RoleEntity_.ID), root.get(RoleEntity_.ID)),
                    cb.equal(cb.lower(authority.get(AuthorityEntity_.CODE)), normalized)
            );
            return cb.exists(subquery);
        };
    }

    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
