package com.identity.adapter.persistence.mapper.jpa.impl;

import com.grab.framework.mapper.IdMapper;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import com.identity.adapter.persistence.entity.AccessInvitationEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.mapper.jpa.AccessInvitationJpaAssembler;
import com.identity.adapter.persistence.repository.jpa.RoleJpaRepository;
import lombok.RequiredArgsConstructor;

import java.util.Optional;

@RequiredArgsConstructor
public class AccessInvitationJpaAssemblerImpl implements AccessInvitationJpaAssembler {
    private final RoleJpaRepository roles;
    private final IdMapper ids;

    @Override
    public AccessInvitationEntity buildFullEntityGraph(
            AccessInvitation source,
            AccessInvitationEntity destination
    ) {
        AccessInvitationEntity entity = destination == null ? new AccessInvitationEntity() : destination;
        entity.setUuid(source.getId().getValue());
        entity.setInviteeEmail(source.getInviteeEmail().value());
        RoleEntity resolvedRole = resolveRole(source.getRoleCode(), source.getScope());
        entity.setRole(resolvedRole);
        entity.setRoleCode(resolvedRole.getCode());
        entity.setScopeKey(source.getScope().key().value());
        entity.setScopeId(source.getScope().scopeId());
        entity.setTokenHash(source.getTokenHash());
        entity.setInvitedBy(source.getInvitedBy().getValue());
        entity.setStatus(source.getStatus());
        entity.setCreatedAt(source.getCreatedAt());
        entity.setUpdatedAt(source.getUpdatedAt());
        entity.setExpiresAt(source.getExpiresAt());
        entity.setAcceptedBy(source.getAcceptedBy() == null ? null : source.getAcceptedBy().getValue());
        return entity;
    }

    @Override
    public AccessInvitation toDomain(AccessInvitationEntity source) {
        String roleCode = source.getRole() != null ? source.getRole().getCode() : source.getRoleCode();
        return new AccessInvitation(
                ids.map(source.getUuid()),
                new Email(source.getInviteeEmail()),
                roleCode,
                AccessScope.from(source.getScopeKey(), source.getScopeId()),
                source.getTokenHash(),
                ids.map(source.getInvitedBy()),
                source.getStatus(),
                source.getCreatedAt(),
                source.getExpiresAt(),
                ids.map(source.getAcceptedBy()),
                source.getUpdatedAt()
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
