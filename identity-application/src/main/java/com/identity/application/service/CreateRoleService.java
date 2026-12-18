package com.identity.application.service;

import com.identity.application.port.inbound.CreateRoleUseCase;

import com.grab.framework.id.IdGenerator;
import com.identity.application.model.write.CreateRoleCommand;
import com.identity.application.model.write.RoleResult;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.policy.impl.RoleAdministrationPolicy;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CreateRoleService implements CreateRoleUseCase {

    private final RoleRepository roleRepository;
    private final RoleAdministrationPolicy roleAdministrationPolicy;
    private final IdGenerator idGenerator;

    public RoleResult execute(CreateRoleCommand command) {
        String roleCode = command.code().trim().toUpperCase(Locale.ROOT);
        if (roleRepository.findByCode(roleCode)
                .filter(existing -> existing.getKind() == RoleKind.SYSTEM)
                .isPresent()) {
            IdentityDomainError error = new IdentityDomainError.SystemRoleModificationForbidden(roleCode);
            throw new IdentityDomainValidationException(
                    error,
                    "Cannot create custom role with system role code: " + roleCode
            );
        }
        if (roleRepository.findByCodeAndScope(roleCode, command.scope()).isPresent()) {
            IdentityServiceError error = new IdentityServiceError.RoleExists(roleCode);
            throw new IdentityServiceException(error, "Role already exists");
        }

        Role role = roleAdministrationPolicy.createCustomRole(
                idGenerator.generateId(),
                roleCode,
                command.name(),
                command.description(),
                command.scope(),
                command.authorityCodes()
        );
        Role savedRole = roleRepository.save(role);
        return toResult(savedRole);
    }

    private RoleResult toResult(Role role) {
        Set<String> authorityCodes = role.getAuthorities().stream()
                .map(Authority::getCode)
                .collect(Collectors.toUnmodifiableSet());
        String scopeKey = role.getScope() == null ? null : role.getScope().key().value();
        String scopeId = role.getScope() == null ? null : role.getScope().scopeId();
        return new RoleResult(
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.getKind().name(),
                role.isActive(),
                role.isAssignable(),
                authorityCodes,
                scopeKey,
                scopeId
        );
    }
}
