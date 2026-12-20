package com.identity.application.service;

import com.grab.framework.id.IdGenerator;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.CreateRoleCommand;
import com.identity.application.model.write.RoleResult;
import com.identity.application.port.inbound.CreateRoleUseCase;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.port.outbound.AuthorityRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.service.RoleCatalogDomainService;
import lombok.RequiredArgsConstructor;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class CreateRoleService implements CreateRoleUseCase {

    private final RoleRepository roleRepository;
    private final AuthorityRepository authorityRepository;
    private final RoleCatalogDomainService roleCatalogService;
    private final IdGenerator idGenerator;

    @Override
    public RoleResult execute(CreateRoleCommand command) {
        String roleCode = roleCatalogService.normalizeRoleCode(command.code());
        Optional<Role> existingGlobal = roleRepository.findByCode(roleCode);
        roleCatalogService.requireNoSystemRoleConflict(roleCode, existingGlobal);

        if (roleRepository.findByCodeAndScope(roleCode, command.scope()).isPresent()) {
            IdentityServiceError error = new IdentityServiceError.RoleExists(roleCode);
            throw new IdentityServiceException(error, "Role already exists");
        }

        Set<String> normalizedCodes = roleCatalogService.normalizeAuthorityCodes(command.authorityCodes());
        Set<Authority> loadedActive = authorityRepository.findActiveByCodes(normalizedCodes);
        Role role = roleCatalogService.createCustomRole(
                idGenerator.generateId(),
                roleCode,
                command.name(),
                command.description(),
                command.scope(),
                normalizedCodes,
                loadedActive,
                existingGlobal
        );
        Role savedRole = roleRepository.save(role);
        return toResult(savedRole);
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
