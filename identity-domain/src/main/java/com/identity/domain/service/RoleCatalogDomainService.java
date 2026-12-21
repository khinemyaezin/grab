package com.identity.domain.service;

import com.grab.framework.id.Id;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.valueobject.AccessScope;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class RoleCatalogDomainService {

    public static final Set<String> RESERVED_SYSTEM_ROLES = Set.of("MERCHANT_ADMIN");

    public String normalizeRoleCode(String rawCode) {
        if (rawCode == null) {
            return "";
        }
        return rawCode.trim().toUpperCase(Locale.ROOT);
    }

    public Set<String> normalizeAuthorityCodes(Set<String> requestedAuthorityCodes) {
        Objects.requireNonNull(requestedAuthorityCodes, "authority codes are required");
        LinkedHashSet<String> normalizedCodes = new LinkedHashSet<>();
        for (String requestedCode : requestedAuthorityCodes) {
            if (requestedCode != null && !requestedCode.isBlank()) {
                normalizedCodes.add(requestedCode.trim().toUpperCase(Locale.ROOT));
            }
        }
        if (normalizedCodes.isEmpty()) {
            IdentityDomainError error = new IdentityDomainError.RoleAuthoritiesRequired();
            throw new IdentityDomainValidationException(error, "A custom role requires at least one authority");
        }
        return Set.copyOf(normalizedCodes);
    }

    public Set<Authority> requireActiveAuthorities(
            Set<String> normalizedRequestedCodes,
            Set<Authority> loadedActiveAuthorities
    ) {
        if (normalizedRequestedCodes == null || normalizedRequestedCodes.isEmpty()) {
            IdentityDomainError error = new IdentityDomainError.RoleAuthoritiesRequired();
            throw new IdentityDomainValidationException(error, "A custom role requires at least one authority");
        }
        Set<Authority> safeActive = loadedActiveAuthorities == null ? Set.of() : loadedActiveAuthorities;
        Set<String> activeCodes = safeActive.stream()
                .filter(Authority::isActive)
                .map(Authority::getCode)
                .collect(Collectors.toSet());
        if (!activeCodes.equals(normalizedRequestedCodes)) {
            LinkedHashSet<String> unavailableCodes = new LinkedHashSet<>(normalizedRequestedCodes);
            unavailableCodes.removeAll(activeCodes);
            IdentityDomainError error = new IdentityDomainError.AuthoritiesUnavailable(Set.copyOf(unavailableCodes));
            throw new IdentityDomainValidationException(error, "One or more authorities are unavailable");
        }
        return safeActive.stream()
                .filter(Authority::isActive)
                .collect(Collectors.toUnmodifiableSet());
    }

    public void requireNoSystemRoleConflict(String normalizedRoleCode, Optional<Role> existingGlobal) {
        boolean isReserved = RESERVED_SYSTEM_ROLES.contains(normalizedRoleCode);
        boolean isExistingSystem = existingGlobal
                .filter(Role::isSystem)
                .isPresent();
        if (isReserved || isExistingSystem) {
            IdentityDomainError error = new IdentityDomainError.SystemRoleModificationForbidden(normalizedRoleCode);
            throw new IdentityDomainValidationException(
                    error,
                    "Cannot create custom role with system role code: " + normalizedRoleCode
            );
        }
    }

    public void requireMutableCustomRole(String normalizedRoleCode, AccessScope scope, Optional<Role> existingGlobal) {
        if (isSystemRoleConflict(normalizedRoleCode, scope, existingGlobal)) {
            IdentityDomainError error = new IdentityDomainError.SystemRoleModificationForbidden(normalizedRoleCode);
            throw new IdentityDomainValidationException(
                    error,
                    "System roles can only be changed through a release migration"
            );
        }
    }

    public boolean isSystemRoleConflict(String normalizedRoleCode, AccessScope scope, Optional<Role> existingGlobal) {
        if (scope == null) {
            return false;
        }
        return existingGlobal
                .filter(Role::isSystem)
                .isPresent();
    }

    public Role createCustomRole(
            Id roleId,
            String roleCode,
            String name,
            String description,
            AccessScope scope,
            Set<String> normalizedAuthorityCodes,
            Set<Authority> loadedActiveAuthorities,
            Optional<Role> existingGlobal
    ) {
        String normalizedCode = normalizeRoleCode(roleCode);
        requireNoSystemRoleConflict(normalizedCode, existingGlobal);
        Set<Authority> resolved = requireActiveAuthorities(normalizedAuthorityCodes, loadedActiveAuthorities);
        return Role.createCustom(roleId, normalizedCode, name, description, scope, resolved);
    }

    public void updateCustomRole(
            Role role,
            AccessScope expectedScope,
            String name,
            String description,
            boolean active,
            Set<String> normalizedAuthorityCodes,
            Set<Authority> loadedActiveAuthorities
    ) {
        Objects.requireNonNull(role, "role is required");
        role.requireOwnedBy(expectedScope);
        Set<Authority> resolved = requireActiveAuthorities(normalizedAuthorityCodes, loadedActiveAuthorities);
        role.update(name, description, active, resolved);
    }

    public Role resolveAssignableRole(
            AccessScope targetScope,
            Optional<Role> scopedRole,
            Optional<Role> globalRole
    ) {
        Optional<Role> candidate = scopedRole.isPresent() ? scopedRole : globalRole;
        if (candidate.isEmpty()) {
            return null;
        }
        Role role = candidate.get();
        role.requireAssignableTo(targetScope);
        return role;
    }
}
