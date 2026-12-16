package com.identity.domain.policy.impl;

import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.policy.RoleDelegationPolicy;
import com.identity.domain.port.outbound.RoleDelegationRuleRepository;
import com.identity.domain.port.outbound.RoleRepository;

import java.util.HashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

public final class RuleBasedRoleDelegationPolicy implements RoleDelegationPolicy {
    private static final String INVITATION_WRITE_AUTHORITY = "ACCESS_INVITATION_WRITE";

    private final RoleDelegationRuleRepository rules;
    private final RoleRepository roles;

    public RuleBasedRoleDelegationPolicy(RoleDelegationRuleRepository rules, RoleRepository roles) {
        this.rules = Objects.requireNonNull(rules, "role delegation rules are required");
        this.roles = Objects.requireNonNull(roles, "role repository is required");
    }

    @Override
    public void requireCanDelegate(Set<String> actorRoleCodes, String requestedRoleCode) {
        Set<String> normalizedActorRoles = (actorRoleCodes == null ? Set.<String>of() : actorRoleCodes).stream()
                .map(RuleBasedRoleDelegationPolicy::normalize)
                .filter(code -> !code.isEmpty())
                .collect(Collectors.toUnmodifiableSet());
        String requested = normalize(requestedRoleCode);

        if (requested.isEmpty() || normalizedActorRoles.isEmpty()) {
            throw forbidden(requested);
        }
        if (rules.existsActiveRule(normalizedActorRoles, requested)) {
            return;
        }
        if (canDelegateByAuthoritySubset(normalizedActorRoles, requested)) {
            return;
        }
        throw forbidden(requested);
    }

    private boolean canDelegateByAuthoritySubset(Set<String> normalizedActorRoles, String requestedRoleCode) {
        Optional<Role> targetOptional = roles.findByCode(requestedRoleCode);
        if (targetOptional.isEmpty()) {
            return false;
        }
        Role targetRole = targetOptional.get();
        if (!targetRole.isActive() || !targetRole.isAssignable()) {
            return false;
        }
        Set<String> targetAuthorities = activeAuthorityCodes(targetRole);
        if (targetAuthorities.isEmpty()) {
            return false;
        }
        Set<Role> actorRoles = roles.findByCodes(normalizedActorRoles);
        Set<String> actorAuthorities = new HashSet<>();
        for (Role actorRole : actorRoles) {
            if (actorRole != null && actorRole.isActive()) {
                actorAuthorities.addAll(activeAuthorityCodes(actorRole));
            }
        }
        if (!actorAuthorities.contains(INVITATION_WRITE_AUTHORITY)) {
            return false;
        }
        return actorAuthorities.containsAll(targetAuthorities);
    }

    private static Set<String> activeAuthorityCodes(Role role) {
        return role.getAuthorities().stream()
                .filter(Authority::isActive)
                .map(Authority::getCode)
                .collect(Collectors.toSet());
    }

    private static IdentityDomainValidationException forbidden(String requested) {
        return new IdentityDomainValidationException(
                new IdentityDomainError.AccessRoleDelegationForbidden(requested),
                "The requested role cannot be delegated by the actor"
        );
    }

    private static String normalize(String roleCode) {
        return roleCode == null ? "" : roleCode.trim().toUpperCase(Locale.ROOT);
    }
}
