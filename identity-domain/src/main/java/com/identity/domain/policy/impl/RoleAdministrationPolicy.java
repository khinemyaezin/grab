package com.identity.domain.policy.impl;

import com.grab.framework.id.Id;
import com.identity.domain.aggregate.Role;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.port.outbound.AuthorityRepository;
import com.identity.domain.valueobject.AccessScope;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

public final class RoleAdministrationPolicy {
    private final AuthorityRepository authorities;

    public RoleAdministrationPolicy(AuthorityRepository authorities) {
        this.authorities = Objects.requireNonNull(authorities, "authority repository is required");
    }

    public static final Set<String> RESERVED_SYSTEM_ROLES = Set.of("MERCHANT_ADMIN");

    public static boolean requiresSessionRevocation(String roleCode) {
        if (roleCode == null) {
            return false;
        }
        String normalizedRoleCode = roleCode.trim();
        return "MERCHANT_ADMIN".equalsIgnoreCase(normalizedRoleCode);
    }

    public Role createCustomRole(
            Id roleId,
            String code,
            String name,
            String description,
            Set<String> requestedAuthorityCodes
    ) {
        return createCustomRole(roleId, code, name, description, null, requestedAuthorityCodes);
    }

    public Role createCustomRole(
            Id roleId,
            String code,
            String name,
            String description,
            AccessScope scope,
            Set<String> requestedAuthorityCodes
    ) {
        if (code != null) {
            String normalizedCode = code.trim().toUpperCase(Locale.ROOT);
            if (RESERVED_SYSTEM_ROLES.contains(normalizedCode)) {
                IdentityDomainError error = new IdentityDomainError.SystemRoleModificationForbidden(code);
                throw new IdentityDomainValidationException(
                        error,
                        "Cannot create custom role with reserved system role code: " + code
                );
            }
        }
        Set<Authority> resolvedAuthorities = requireActiveAuthorities(requestedAuthorityCodes);
        return Role.createCustom(roleId, code, name, description, scope, resolvedAuthorities);
    }

    public void updateCustomRole(
            Role role,
            String name,
            String description,
            boolean active,
            Set<String> requestedAuthorityCodes
    ) {
        Objects.requireNonNull(role, "role is required");
        Set<Authority> resolvedAuthorities = requireActiveAuthorities(requestedAuthorityCodes);
        role.updateDetails(name, description);
        if (active) {
            role.activate();
        } else {
            role.deactivate();
        }
        role.replaceAuthorities(resolvedAuthorities);
    }

    public void changeAuthority(Role role, String authorityCode, boolean assign) {
        Set<Authority> resolvedAuthorities = requireActiveAuthorities(Set.of(authorityCode));
        Authority authority = resolvedAuthorities.iterator().next();
        if (assign) {
            role.assignAuthority(authority);
        } else {
            role.revokeAuthority(authority);
        }
    }

    private Set<Authority> requireActiveAuthorities(Set<String> requestedAuthorityCodes) {
        Objects.requireNonNull(requestedAuthorityCodes, "authority codes are required");
        LinkedHashSet<String> normalizedCodes = new LinkedHashSet<>();
        for (String requestedAuthorityCode : requestedAuthorityCodes) {
            if (requestedAuthorityCode != null) {
                normalizedCodes.add(requestedAuthorityCode.trim().toUpperCase(Locale.ROOT));
            }
        }
        if (normalizedCodes.isEmpty()) {
            throw new IdentityDomainValidationException(
                    new IdentityDomainError.RoleAuthoritiesRequired(),
                    "A custom role requires at least one authority"
            );
        }
        Set<Authority> activeAuthorities = authorities.findActiveByCodes(normalizedCodes);
        Set<String> activeCodes = activeAuthorities.stream()
                .map(Authority::getCode)
                .collect(Collectors.toSet());
        if (!activeCodes.equals(normalizedCodes)) {
            LinkedHashSet<String> unavailableCodes = new LinkedHashSet<>(normalizedCodes);
            unavailableCodes.removeAll(activeCodes);
            throw new IdentityDomainValidationException(
                    new IdentityDomainError.AuthoritiesUnavailable(Set.copyOf(unavailableCodes)),
                    "One or more authorities are unavailable"
            );
        }
        return Set.copyOf(activeAuthorities);
    }
}
