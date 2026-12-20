package com.grab.security.core.scope;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public final class ScopeAuthorizationEngine {

    private static final Logger log = Loggers.getLogger(ScopeAuthorizationEngine.class);

    private final ScopeHierarchyGraph hierarchyGraph;
    private final Map<String, ScopeTargetResolver> resolversByType;

    public ScopeAuthorizationEngine(ScopeHierarchyGraph hierarchyGraph) {
        this(hierarchyGraph, List.of());
    }

    public ScopeAuthorizationEngine(
            ScopeHierarchyGraph hierarchyGraph,
            List<ScopeTargetResolver> resolvers
    ) {
        this.hierarchyGraph = Objects.requireNonNull(hierarchyGraph, "hierarchyGraph is required");
        Objects.requireNonNull(resolvers, "resolvers are required");
        this.resolversByType = indexResolvers(resolvers);
    }

    public void authorize(Optional<AuthenticatedActor> actorOptional, ScopeRequirement requirement) {
        Objects.requireNonNull(actorOptional, "actorOptional is required");
        Objects.requireNonNull(requirement, "requirement is required");

        if (actorOptional.isEmpty()) {
            ScopeAuthorizationError error = new ScopeAuthorizationError.ActorMissing();
            throw new ScopeAuthorizationException(error, "Authenticated actor is required");
        }

        AuthenticatedActor actor = actorOptional.get();
        AccessContext accessContext = actor.accessContext();
        if (accessContext == null) {
            ScopeAuthorizationError error = new ScopeAuthorizationError.ContextMissing();
            throw new ScopeAuthorizationException(error, "Active access context is required");
        }

        String rawScopeKey = accessContext.scopeKey();
        String rawScopeId = accessContext.scopeId();
        if (isBlank(rawScopeKey) || isBlank(rawScopeId)) {
            ScopeAuthorizationError error = new ScopeAuthorizationError.ContextMissing();
            throw new ScopeAuthorizationException(error, "Active access context scopeKey and scopeId are required");
        }

        String trimmedScopeKey = rawScopeKey.trim();
        String actorScopeKey = trimmedScopeKey.toLowerCase(Locale.ROOT);
        String actorScopeId = rawScopeId.trim();

        verifyAllowedScopes(actorScopeKey, requirement);
        verifyExplicitScopeId(actorScopeKey, actorScopeId, requirement);
        verifyTargetResourceOwnership(actorScopeKey, actorScopeId, requirement);
    }

    private void verifyAllowedScopes(String actorScopeKey, ScopeRequirement requirement) {
        Set<String> allowedScopes = requirement.allowedScopes();
        if (allowedScopes.isEmpty()) {
            Map<String, Object> details = Map.of("actorScopeKey", actorScopeKey);
            throw scopeDenied("No allowedScopes configured", details);
        }
        Set<String> impliedScopes = hierarchyGraph.impliedScopeKeys(actorScopeKey);
        boolean matched = false;
        for (String allowedScope : allowedScopes) {
            if (impliedScopes.contains(allowedScope)) {
                matched = true;
                break;
            }
        }
        if (!matched) {
            Map<String, Object> details = Map.of(
                    "actorScopeKey", actorScopeKey,
                    "allowedScopes", allowedScopes
            );
            throw scopeDenied("Actor scope key is not authorized for operation", details);
        }
    }

    private void verifyExplicitScopeId(
            String actorScopeKey,
            String actorScopeId,
            ScopeRequirement requirement
    ) {
        if (!requirement.scopeIdRequired()) {
            return;
        }
        if (hierarchyGraph.isRootScope(actorScopeKey)) {
            return;
        }
        Optional<String> resolvedScopeId = requirement.targetScopeId();
        if (resolvedScopeId.isEmpty()) {
            Map<String, Object> details = Map.of("actorScopeKey", actorScopeKey);
            throw scopeDenied("Target scopeId could not be resolved", details);
        }
        String targetScopeId = resolvedScopeId.get();
        if (!actorScopeId.equals(targetScopeId)) {
            Map<String, Object> details = Map.of(
                    "actorScopeKey", actorScopeKey,
                    "actorScopeId", actorScopeId,
                    "targetScopeId", targetScopeId
            );
            throw scopeDenied("Actor scopeId does not match target scopeId", details);
        }
    }

    private void verifyTargetResourceOwnership(
            String actorScopeKey,
            String actorScopeId,
            ScopeRequirement requirement
    ) {
        Optional<ScopeRequirement.ResourceTarget> targetOptional = requirement.resourceTarget();
        if (targetOptional.isEmpty()) {
            return;
        }
        if (hierarchyGraph.isRootScope(actorScopeKey)) {
            return;
        }
        ScopeRequirement.ResourceTarget target = targetOptional.get();
        String resourceType = target.resourceType();
        Optional<String> resolvedResourceId = target.resourceId();
        if (resolvedResourceId.isEmpty()) {
            Map<String, Object> details = Map.of("resourceType", resourceType);
            throw scopeDenied("Target resourceId could not be resolved", details);
        }
        ScopeTargetResolver resolver = resolversByType.get(resourceType);
        if (resolver == null) {
            Map<String, Object> details = Map.of("resourceType", resourceType);
            throw scopeDenied("No ScopeTargetResolver registered for resourceType", details);
        }
        String resourceId = resolvedResourceId.get();
        ScopeTargetResolution resolution = resolver.resolve(resourceId);
        if (resolution == null) {
            Map<String, Object> details = Map.of(
                    "resourceType", resourceType,
                    "resourceId", resourceId
            );
            throw scopeDenied("ScopeTargetResolver returned null resolution", details);
        }
        switch (resolution) {
            case ScopeTargetResolution.NotFound ignored -> {
                return;
            }
            case ScopeTargetResolution.Unresolvable(String reason) -> {
                Map<String, Object> details = Map.of(
                        "resourceType", resourceType,
                        "resourceId", resourceId,
                        "reason", reason
                );
                throw scopeDenied("Target resource ownership is unresolvable: " + reason, details);
            }
            case ScopeTargetResolution.Owned owned -> {
                verifyOwnedBindings(actorScopeKey, actorScopeId, resourceType, resourceId, owned);
            }
        }
    }

    private void verifyOwnedBindings(
            String actorScopeKey,
            String actorScopeId,
            String resourceType,
            String resourceId,
            ScopeTargetResolution.Owned owned
    ) {
        ScopeBinding leafBinding = owned.leafBinding();
        String leafScopeKey = leafBinding.scopeKey();
        boolean impliesLeaf = hierarchyGraph.implies(actorScopeKey, leafScopeKey);
        if (!impliesLeaf) {
            Map<String, Object> details = Map.of(
                    "actorScopeKey", actorScopeKey,
                    "leafScopeKey", leafScopeKey,
                    "resourceType", resourceType,
                    "resourceId", resourceId
            );
            throw scopeDenied("Actor scope does not imply target resource scope", details);
        }
        List<ScopeBinding> bindings = owned.allBindings();
        boolean hasActorScopeBinding = false;
        boolean matchedScopeId = false;
        for (ScopeBinding binding : bindings) {
            String bindingScopeKey = binding.scopeKey();
            if (actorScopeKey.equals(bindingScopeKey)) {
                hasActorScopeBinding = true;
                String bindingScopeId = binding.scopeId();
                if (actorScopeId.equals(bindingScopeId)) {
                    matchedScopeId = true;
                    break;
                }
            }
        }
        if (!hasActorScopeBinding) {
            log.warn(
                    "ScopeTargetResolver omitted binding for implied actor scope: actorScopeKey={}, leafScopeKey={}, resourceType={}, resourceId={}",
                    actorScopeKey,
                    leafScopeKey,
                    resourceType,
                    resourceId
            );
            Map<String, Object> details = Map.of(
                    "actorScopeKey", actorScopeKey,
                    "leafScopeKey", leafScopeKey,
                    "resourceType", resourceType,
                    "resourceId", resourceId
            );
            throw scopeDenied("ScopeTargetResolver omitted binding for implied actor scope", details);
        }
        if (!matchedScopeId) {
            Map<String, Object> details = Map.of(
                    "actorScopeKey", actorScopeKey,
                    "actorScopeId", actorScopeId,
                    "resourceType", resourceType,
                    "resourceId", resourceId
            );
            throw scopeDenied("Actor does not own target resource", details);
        }
    }

    private static ScopeAuthorizationException scopeDenied(String reason, Map<String, Object> details) {
        ScopeAuthorizationError error = new ScopeAuthorizationError.ScopeDenied(reason, details);
        return new ScopeAuthorizationException(error, reason);
    }

    private static Map<String, ScopeTargetResolver> indexResolvers(List<ScopeTargetResolver> resolvers) {
        Map<String, ScopeTargetResolver> indexed = new LinkedHashMap<>();
        for (ScopeTargetResolver resolver : resolvers) {
            Objects.requireNonNull(resolver, "resolver must not be null");
            String rawType = resolver.resourceType();
            if (isBlank(rawType)) {
                throw new IllegalArgumentException("ScopeTargetResolver resourceType must not be blank");
            }
            String trimmed = rawType.trim();
            String normalizedType = trimmed.toLowerCase(Locale.ROOT);
            if (indexed.containsKey(normalizedType)) {
                throw new IllegalArgumentException("Duplicate ScopeTargetResolver for resourceType: " + normalizedType);
            }
            indexed.put(normalizedType, resolver);
        }
        return Collections.unmodifiableMap(indexed);
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
