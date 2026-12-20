package com.identity.adapter.persistence.mapper.jpa.impl;

import com.grab.framework.mapper.IdMapper;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.valueobject.AccessScope;
import com.identity.adapter.persistence.entity.AccessAssignmentEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.mapper.jpa.AccessAssignmentJpaAssembler;
import com.identity.adapter.persistence.repository.jpa.RoleJpaRepository;
import com.identity.adapter.persistence.repository.jpa.UserJpaRepository;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class AccessAssignmentJpaAssemblerImpl implements AccessAssignmentJpaAssembler {
    private final UserJpaRepository users;
    private final RoleJpaRepository roles;
    private final IdMapper ids;

    @Override
    public AccessAssignmentEntity buildFullEntityGraph(
            AccessAssignment source,
            AccessAssignmentEntity destination
    ) {
        AccessAssignmentEntity entity = destination == null ? new AccessAssignmentEntity() : destination;
        entity.setUuid(source.getId().getValue());
        entity.setUser(users.findByUuid(source.getUserId().getValue()).orElseThrow());
        RoleEntity resolvedRole = resolveRole(source.getRoleCode(), source.getScope());
        entity.setRole(resolvedRole);
        entity.setRoleCode(resolvedRole.getCode());
        entity.setScopeKey(source.getScope().key().value());
        entity.setScopeId(source.getScope().scopeId());
        entity.setStatus(source.getStatus());
        entity.setAssignedBy(source.getAssignedBy() == null ? null : source.getAssignedBy().getValue());
        entity.setCreatedAt(source.getCreatedAt());
        entity.setUpdatedAt(source.getUpdatedAt());
        entity.setExpiresAt(source.getExpiresAt());
        return entity;
    }

    @Override
    public AccessAssignment toDomain(AccessAssignmentEntity source) {
        String roleCode = source.getRole() != null ? source.getRole().getCode() : source.getRoleCode();
        return new AccessAssignment(
                ids.map(source.getUuid()),
                ids.map(source.getUser().getUuid()),
                roleCode,
                AccessScope.from(source.getScopeKey(), source.getScopeId()),
                source.getStatus(),
                ids.map(source.getAssignedBy()),
                source.getCreatedAt(),
                source.getUpdatedAt(),
                source.getExpiresAt()
        );
    }

    private RoleEntity resolveRole(String roleCode, AccessScope scope) {
        if (scope != null) {
            String scopeKey = scope.key().value();
            String scopeId = scope.scopeId();
            Optional<RoleEntity> scoped = roles.findByCodeAndScopeKeyAndScopeId(roleCode, scopeKey, scopeId);
            if (scoped.isPresent()) {
                return scoped.get();
            }
        }
        Optional<RoleEntity> globalRole = roles.findByCodeAndScopeKeyIsNull(roleCode);
        if (globalRole.isPresent()) {
            return globalRole.get();
        }
        return roles.findByCode(roleCode).orElseThrow();
    }
}
