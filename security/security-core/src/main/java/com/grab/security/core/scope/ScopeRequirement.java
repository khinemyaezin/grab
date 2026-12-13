package com.grab.security.core.scope;

import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public record ScopeRequirement(
        Set<String> allowedScopes,
        boolean scopeIdRequired,
        Optional<String> targetScopeId,
        Optional<ResourceTarget> resourceTarget
) {

    public ScopeRequirement {
        Objects.requireNonNull(allowedScopes, "allowedScopes are required");
        Set<String> normalizedScopes = new LinkedHashSet<>();
        for (String scope : allowedScopes) {
            if (scope != null && !scope.isBlank()) {
                String trimmed = scope.trim();
                String normalized = trimmed.toLowerCase(Locale.ROOT);
                normalizedScopes.add(normalized);
            }
        }
        allowedScopes = Set.copyOf(normalizedScopes);
        targetScopeId = normalizeOptional(targetScopeId);
        resourceTarget = resourceTarget == null ? Optional.empty() : resourceTarget;
    }

    public static ScopeRequirement ofScopes(Set<String> allowedScopes) {
        return new ScopeRequirement(allowedScopes, false, Optional.empty(), Optional.empty());
    }

    public static ScopeRequirement withScopeId(Set<String> allowedScopes, Optional<String> targetScopeId) {
        return new ScopeRequirement(allowedScopes, true, targetScopeId, Optional.empty());
    }

    public static ScopeRequirement withResource(
            Set<String> allowedScopes,
            String resourceType,
            Optional<String> resourceId
    ) {
        ResourceTarget target = new ResourceTarget(resourceType, resourceId);
        Optional<ResourceTarget> optionalTarget = Optional.of(target);
        return new ScopeRequirement(allowedScopes, false, Optional.empty(), optionalTarget);
    }

    public static ScopeRequirement withScopeIdAndResource(
            Set<String> allowedScopes,
            Optional<String> targetScopeId,
            String resourceType,
            Optional<String> resourceId
    ) {
        ResourceTarget target = new ResourceTarget(resourceType, resourceId);
        Optional<ResourceTarget> optionalTarget = Optional.of(target);
        return new ScopeRequirement(allowedScopes, true, targetScopeId, optionalTarget);
    }

    public record ResourceTarget(String resourceType, Optional<String> resourceId) {

        public ResourceTarget {
            Objects.requireNonNull(resourceType, "resourceType is required");
            String trimmedType = resourceType.trim();
            if (trimmedType.isEmpty()) {
                throw new IllegalArgumentException("resourceType must not be blank");
            }
            resourceType = trimmedType.toLowerCase(Locale.ROOT);
            resourceId = normalizeOptional(resourceId);
        }
    }

    private static Optional<String> normalizeOptional(Optional<String> optional) {
        if (optional == null || optional.isEmpty()) {
            return Optional.empty();
        }
        String raw = optional.get();
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        String trimmed = raw.trim();
        return Optional.of(trimmed);
    }
}
