package com.identity.application.service;

import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.RoleResult;
import com.identity.application.model.write.UpdateRoleCommand;
import com.identity.application.port.inbound.UpdateRoleUseCase;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.policy.impl.RoleAdministrationPolicy;
import com.identity.domain.port.outbound.RoleRepository;
import lombok.RequiredArgsConstructor;

import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class UpdateRoleService implements UpdateRoleUseCase {

    private final RoleRepository roleRepository;
    private final RoleAdministrationPolicy roleAdministrationPolicy;

    @Override
    public RoleResult execute(UpdateRoleCommand command) {
        String roleCode = command.roleCode().trim().toUpperCase(Locale.ROOT);
        Optional<Role> existing = roleRepository.findByCodeAndScope(roleCode, command.scope());
        if (existing.isEmpty()) {
            if (command.scope() != null
                    && roleRepository.findByCode(roleCode)
                    .filter(r -> r.getKind() == RoleKind.SYSTEM)
                    .isPresent()) {
                IdentityDomainError error = new IdentityDomainError.SystemRoleModificationForbidden(roleCode);
                throw new IdentityDomainValidationException(
                        error,
                        "System roles can only be changed through a release migration"
                );
            }
            IdentityServiceError error = new IdentityServiceError.RoleNotFound(roleCode);
            throw new IdentityServiceException(error, "Role not found");
        }

        Role role = existing.get();
        role.requireOwnedBy(command.scope());
        roleAdministrationPolicy.updateCustomRole(
                role,
                command.name(),
                command.description(),
                command.active(),
                command.authorityCodes()
        );
        Role saved = roleRepository.save(role);
        return toResult(saved);
    }

    private static RoleResult toResult(Role role) {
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
