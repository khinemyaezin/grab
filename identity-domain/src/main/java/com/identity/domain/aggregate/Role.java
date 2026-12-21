package com.identity.domain.aggregate;

import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.id.Id;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.event.RoleAuthorityChangedEvent;
import com.identity.domain.event.RoleCreatedEvent;
import com.identity.domain.event.RoleDetailsUpdatedEvent;
import com.identity.domain.event.RoleStatusChangedEvent;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.valueobject.AccessScope;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Getter
public class Role extends AggregateRoot<Id> {
    private static final Pattern ROLE_CODE_PATTERN = Pattern.compile("[A-Z][A-Z0-9_]*");

    private final String code;
    private String name;
    private String description;
    private final RoleKind kind;
    private boolean active;
    private boolean assignable;
    private final AccessScope scope;
    private final Set<Authority> authorities;

    private Role(
            Id id,
            String code,
            String name,
            String description,
            RoleKind kind,
            boolean active,
            boolean assignable,
            AccessScope scope,
            Set<Authority> authorities
    ) {
        super(id);
        this.code = normalizeRoleCode(code);
        this.name = validateName(name);
        this.description = description;
        this.kind = Objects.requireNonNull(kind, "role kind is required");
        if (this.kind == RoleKind.SYSTEM && scope != null) {
            IdentityDomainError error = new IdentityDomainError.SystemRoleScopeForbidden(this.code);
            throw new IdentityDomainValidationException(
                    error,
                    "System roles cannot belong to a specific access scope"
            );
        }
        this.active = active;
        this.assignable = assignable;
        this.scope = scope;
        this.authorities = normalizeAuthorities(authorities);
    }

    public static Role createCustom(
            Id id,
            String code,
            String name,
            String description,
            Set<Authority> authorities
    ) {
        return createCustom(id, code, name, description, null, authorities);
    }

    public static Role createCustom(
            Id id,
            String code,
            String name,
            String description,
            AccessScope scope,
            Set<Authority> authorities
    ) {
        LinkedHashSet<Authority> normalizedAuthorities = requireNonEmptyActiveAuthorities(authorities);
        Role role = new Role(
                id,
                code,
                name,
                description,
                RoleKind.CUSTOM,
                true,
                true,
                scope,
                normalizedAuthorities
        );
        Set<String> codes = role.authorityCodes();
        LocalDateTime now = LocalDateTime.now();
        RoleCreatedEvent createdEvent = new RoleCreatedEvent(
                id,
                role.code,
                role.name,
                description,
                role.active,
                codes,
                now
        );
        role.addEvent(createdEvent);
        return role;
    }

    public static Role createSystemPending(Id id, String code, String name, String description) {
        Role role = new Role(id, code, name, description, RoleKind.SYSTEM, false, false, null, Set.of());
        LocalDateTime now = LocalDateTime.now();
        RoleCreatedEvent createdEvent = new RoleCreatedEvent(
                id,
                role.code,
                role.name,
                description,
                false,
                Set.of(),
                now
        );
        role.addEvent(createdEvent);
        return role;
    }

    public static Role rehydrate(
            Id id,
            String code,
            String name,
            String description,
            RoleKind kind,
            boolean active,
            boolean assignable,
            Set<Authority> authorities
    ) {
        return rehydrate(id, code, name, description, kind, active, assignable, null, authorities);
    }

    public static Role rehydrate(
            Id id,
            String code,
            String name,
            String description,
            RoleKind kind,
            boolean active,
            boolean assignable,
            AccessScope scope,
            Set<Authority> authorities
    ) {
        return new Role(id, code, name, description, kind, active, assignable, scope, authorities);
    }

    public void updateDetails(String name, String description) {
        requireCustomRole();
        String validatedName = validateName(name);
        LocalDateTime now = LocalDateTime.now();
        applyDetails(validatedName, description, now);
    }

    public void activate() {
        requireCustomRole();
        LocalDateTime now = LocalDateTime.now();
        applyActiveStatus(true, now);
    }

    public void deactivate() {
        requireCustomRole();
        LocalDateTime now = LocalDateTime.now();
        applyActiveStatus(false, now);
    }

    public void update(String name, String description, boolean active, Set<Authority> nextAuthorities) {
        requireCustomRole();
        String validatedName = validateName(name);
        LinkedHashSet<Authority> normalized = requireNonEmptyActiveAuthorities(nextAuthorities);
        LocalDateTime now = LocalDateTime.now();
        applyDetails(validatedName, description, now);
        applyActiveStatus(active, now);
        applyAuthorities(normalized, now);
    }

    public void assignAuthority(Authority authority) {
        requireCustomRole();
        Authority requiredAuthority = Objects.requireNonNull(authority, "authority is required");
        requireActiveAuthority(requiredAuthority);
        if (authorities.add(requiredAuthority)) {
            LocalDateTime now = LocalDateTime.now();
            addAuthorityChangedEvent(requiredAuthority.getCode(), true, now);
        }
    }

    public void revokeAuthority(Authority authority) {
        requireCustomRole();
        Authority requiredAuthority = Objects.requireNonNull(authority, "authority is required");
        if (authorities.contains(requiredAuthority) && authorities.size() == 1) {
            throw authoritiesRequired();
        }
        if (authorities.remove(requiredAuthority)) {
            LocalDateTime now = LocalDateTime.now();
            addAuthorityChangedEvent(requiredAuthority.getCode(), false, now);
        }
    }

    public void reconcileSystemAuthorities(Set<Authority> reconciledAuthorities) {
        if (!isSystem()) {
            IdentityDomainError error = new IdentityDomainError.InvalidRoleLifecycleOperation(
                    code,
                    "reconcileSystemAuthorities"
            );
            throw new IdentityDomainValidationException(
                    error,
                    "reconcileSystemAuthorities only applies to SYSTEM roles"
            );
        }
        LinkedHashSet<Authority> nextAuthorities = normalizeAuthorities(reconciledAuthorities);
        LocalDateTime now = LocalDateTime.now();
        applyAuthorities(nextAuthorities, now);
        applyActiveStatus(true, now);
        this.assignable = true;
    }

    public void suspendUntilDeclared(boolean hasAppliedDeclaration) {
        if (!isSystem()) {
            IdentityDomainError error = new IdentityDomainError.InvalidRoleLifecycleOperation(
                    code,
                    "suspendUntilDeclared"
            );
            throw new IdentityDomainValidationException(
                    error,
                    "Only SYSTEM roles can be suspended by a declaration"
            );
        }
        if (!hasAppliedDeclaration) {
            LocalDateTime now = LocalDateTime.now();
            applyActiveStatus(false, now);
            this.assignable = false;
        }
    }

    public void replaceAuthorities(Set<Authority> nextAuthorities) {
        requireCustomRole();
        LinkedHashSet<Authority> normalized = requireNonEmptyActiveAuthorities(nextAuthorities);
        LocalDateTime now = LocalDateTime.now();
        applyAuthorities(normalized, now);
    }

    public void requireRemovable(boolean hasActiveAssignments, boolean hasPendingInvitations) {
        requireCustomRole();
        if (hasActiveAssignments || hasPendingInvitations) {
            IdentityDomainError error = new IdentityDomainError.RoleInUse(code);
            throw new IdentityDomainValidationException(
                    error,
                    "Role is currently referenced by active assignments or pending invitations"
            );
        }
    }

    public boolean isSystem() {
        return kind == RoleKind.SYSTEM;
    }

    public boolean isCustom() {
        return kind == RoleKind.CUSTOM;
    }

    public boolean isScoped() {
        return scope != null;
    }

    public boolean belongsTo(AccessScope targetScope) {
        return Objects.equals(this.scope, targetScope);
    }

    public void requireOwnedBy(AccessScope expectedScope) {
        if (!belongsTo(expectedScope)) {
            String expectedKey = expectedScope == null ? null : expectedScope.key().value();
            String expectedId = expectedScope == null ? null : expectedScope.scopeId();
            IdentityDomainError error = new IdentityDomainError.RoleScopeMismatch(code, expectedKey, expectedId);
            throw new IdentityDomainValidationException(error, "Role is not owned by the requested access scope");
        }
    }

    public void requireAssignableTo(AccessScope targetScope) {
        requireAssignable();
        if (this.scope != null && !this.scope.equals(targetScope)) {
            String targetKey = targetScope == null ? null : targetScope.key().value();
            String targetId = targetScope == null ? null : targetScope.scopeId();
            IdentityDomainError error = new IdentityDomainError.RoleScopeMismatch(code, targetKey, targetId);
            throw new IdentityDomainValidationException(error, "Role cannot be assigned outside its owning access scope");
        }
    }

    public Set<Authority> getAuthorities() {
        return Set.copyOf(authorities);
    }

    public void requireAssignable() {
        if (!active || !assignable) {
            IdentityDomainError error = new IdentityDomainError.RoleNotAssignable(code);
            throw new IdentityDomainValidationException(
                    error,
                    "Role is not available for new assignments"
            );
        }
    }

    private void applyDetails(String validatedName, String nextDescription, LocalDateTime now) {
        this.name = validatedName;
        this.description = nextDescription;
        Id roleId = getId();
        RoleDetailsUpdatedEvent event = new RoleDetailsUpdatedEvent(roleId, this.name, nextDescription, now);
        addEvent(event);
    }

    private void applyActiveStatus(boolean nextActive, LocalDateTime now) {
        if (this.active == nextActive) {
            return;
        }
        this.active = nextActive;
        Id roleId = getId();
        String scopeKey = scope == null ? null : scope.key().value();
        String scopeId = scope == null ? null : scope.scopeId();
        RoleStatusChangedEvent event = new RoleStatusChangedEvent(
                roleId,
                code,
                scopeKey,
                scopeId,
                nextActive,
                now
        );
        addEvent(event);
    }

    private void applyAuthorities(Set<Authority> nextAuthorities, LocalDateTime now) {
        Set<String> currentCodes = authorityCodes();
        Set<String> nextCodes = nextAuthorities.stream()
                .map(Authority::getCode)
                .collect(Collectors.toSet());
        for (Authority current : this.authorities) {
            String authorityCode = current.getCode();
            if (!nextCodes.contains(authorityCode)) {
                addAuthorityChangedEvent(authorityCode, false, now);
            }
        }
        for (Authority next : nextAuthorities) {
            String authorityCode = next.getCode();
            if (!currentCodes.contains(authorityCode)) {
                addAuthorityChangedEvent(authorityCode, true, now);
            }
        }
        this.authorities.clear();
        this.authorities.addAll(nextAuthorities);
    }

    private void addAuthorityChangedEvent(String authorityCode, boolean assigned, LocalDateTime now) {
        Id roleId = getId();
        String scopeKey = scope == null ? null : scope.key().value();
        String scopeId = scope == null ? null : scope.scopeId();
        RoleAuthorityChangedEvent event = new RoleAuthorityChangedEvent(
                roleId,
                code,
                scopeKey,
                scopeId,
                authorityCode,
                assigned,
                now
        );
        addEvent(event);
    }

    private void requireCustomRole() {
        if (isSystem()) {
            IdentityDomainError error = new IdentityDomainError.SystemRoleModificationForbidden(code);
            throw new IdentityDomainValidationException(
                    error,
                    "System roles can only be changed through a release migration"
            );
        }
    }

    private Set<String> authorityCodes() {
        return authorities.stream()
                .map(Authority::getCode)
                .collect(Collectors.toUnmodifiableSet());
    }

    private static LinkedHashSet<Authority> normalizeAuthorities(Set<Authority> values) {
        Objects.requireNonNull(values, "authorities are required");
        LinkedHashSet<Authority> normalizedAuthorities = new LinkedHashSet<>();
        for (Authority authority : values) {
            Authority required = Objects.requireNonNull(authority, "authority is required");
            normalizedAuthorities.add(required);
        }
        return normalizedAuthorities;
    }

    private static LinkedHashSet<Authority> requireNonEmptyActiveAuthorities(Set<Authority> values) {
        LinkedHashSet<Authority> normalizedAuthorities = normalizeAuthorities(values);
        LinkedHashSet<String> inactiveCodes = new LinkedHashSet<>();
        for (Authority authority : normalizedAuthorities) {
            if (!authority.isActive()) {
                inactiveCodes.add(authority.getCode());
            }
        }
        if (!inactiveCodes.isEmpty()) {
            Set<String> unavailable = Set.copyOf(inactiveCodes);
            IdentityDomainError error = new IdentityDomainError.AuthoritiesUnavailable(unavailable);
            throw new IdentityDomainValidationException(error, "One or more authorities are unavailable");
        }
        if (normalizedAuthorities.isEmpty()) {
            throw authoritiesRequired();
        }
        return normalizedAuthorities;
    }

    private static void requireActiveAuthority(Authority authority) {
        if (!authority.isActive()) {
            Set<String> unavailable = Set.of(authority.getCode());
            IdentityDomainError error = new IdentityDomainError.AuthoritiesUnavailable(unavailable);
            throw new IdentityDomainValidationException(error, "One or more authorities are unavailable");
        }
    }

    private static String normalizeRoleCode(String value) {
        if (value == null) {
            throw invalidRoleCode(null);
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ROLE_CODE_PATTERN.matcher(normalized).matches()) {
            throw invalidRoleCode(value);
        }
        return normalized;
    }

    private static String validateName(String value) {
        if (value == null || value.isBlank()) {
            IdentityDomainError error = new IdentityDomainError.InvalidRoleName();
            throw new IdentityDomainValidationException(error, "Role name is required");
        }
        return value.trim();
    }

    private static IdentityDomainValidationException invalidRoleCode(String code) {
        IdentityDomainError error = new IdentityDomainError.InvalidRoleCode(String.valueOf(code));
        return new IdentityDomainValidationException(error, "Invalid role code");
    }

    private static IdentityDomainValidationException authoritiesRequired() {
        IdentityDomainError error = new IdentityDomainError.RoleAuthoritiesRequired();
        return new IdentityDomainValidationException(error, "A custom role requires at least one authority");
    }
}
