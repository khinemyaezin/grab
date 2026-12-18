package com.identity.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.identity.adapter.persistence.entity.AuthorityEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.repository.jpa.AuthorityJpaRepository;
import com.identity.adapter.persistence.repository.jpa.RoleJpaRepository;
import com.identity.adapter.persistence.specification.jpa.RoleSearchSpecification;
import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.RoleListView;
import com.identity.application.model.read.RoleNameView;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.application.model.read.RoleView;
import com.identity.application.port.outbound.RoleQueryPort;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class RoleQueryAdapter implements RoleQueryPort {

    private final RoleJpaRepository jpaRepository;
    private final AuthorityJpaRepository authorityJpaRepository;
    private final PersistenceExecutor executor;

    @Override
    public List<RoleView> queryByName(String name) {
        return executor.query("Role", () -> jpaRepository.findTop5ByNameStartingWithIgnoreCase(name).stream()
                .<RoleView>map(role -> new RoleNameView(role.getId(), role.getName(), role.getCode()))
                .toList());
    }

    @Override
    public Page<RoleListView> search(RoleSearchCriteria criteria, Pageable pageable) {
        return executor.query("Role", () -> jpaRepository
                .findAll(RoleSearchSpecification.fromCriteria(criteria), pageable)
                .map(RoleQueryAdapter::toRoleListView));
    }

    @Override
    public List<RoleListView> findAllByScopeIsNullOrScope(String scopeKey, String scopeId) {
        if (scopeKey == null || scopeKey.isBlank() || scopeId == null || scopeId.isBlank()) {
            return List.of();
        }
        String normalizedScopeKey = scopeKey.trim();
        String normalizedScopeId = scopeId.trim();
        return executor.query("Role", () -> jpaRepository
                .findAllByScopeKeyIsNullOrScopeKeyAndScopeId(normalizedScopeKey, normalizedScopeId)
                .stream()
                .map(RoleQueryAdapter::toRoleListView)
                .toList());
    }

    @Override
    public Map<String, Set<String>> findActiveRoleAuthoritiesByCodes(Set<String> roleCodes) {
        if (roleCodes == null || roleCodes.isEmpty()) {
            return Map.of();
        }
        return executor.query("Role", () -> {
            List<RoleEntity> entities = jpaRepository.findByCodeIn(roleCodes);
            return entities.stream()
                    .filter(RoleEntity::isActive)
                    .collect(Collectors.toMap(
                            RoleEntity::getCode,
                            role -> role.getAuthorities().stream()
                                    .map(AuthorityEntity::getCode)
                                    .collect(Collectors.toSet()),
                            (first, ignored) -> first
                    ));
        });
    }

    @Override
    public List<AssignableAuthorityView> findActiveAuthoritiesByCodes(Set<String> authorityCodes) {
        if (authorityJpaRepository == null || authorityCodes == null || authorityCodes.isEmpty()) {
            return List.of();
        }
        return executor.query("Role", () -> toAssignableAuthorityViews(
                authorityJpaRepository.findByCodeInAndActiveTrue(authorityCodes)
        ));
    }

    @Override
    public List<AssignableAuthorityView> findAllActiveAuthorities() {
        if (authorityJpaRepository == null) {
            return List.of();
        }
        return executor.query("Role", () -> toAssignableAuthorityViews(
                authorityJpaRepository.findByActiveTrue()
        ));
    }

    private static RoleListView toRoleListView(RoleEntity role) {
        Set<String> authorityCodes = role.getAuthorities().stream()
                .map(AuthorityEntity::getCode)
                .collect(Collectors.toSet());
        return new RoleListView(
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.getKind().name(),
                role.isActive(),
                role.isAssignable(),
                authorityCodes,
                role.getScopeKey(),
                role.getScopeId()
        );
    }

    private static List<AssignableAuthorityView> toAssignableAuthorityViews(List<AuthorityEntity> entities) {
        return entities.stream()
                .filter(AuthorityEntity::isEffective)
                .sorted(Comparator.comparing(AuthorityEntity::getCategory).thenComparing(AuthorityEntity::getCode))
                .map(entity -> new AssignableAuthorityView(
                        entity.getCode(),
                        entity.getCategory(),
                        entity.getName(),
                        entity.getDescription()
                ))
                .toList();
    }
}
