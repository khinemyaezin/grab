package com.grab.service.merchandising.inventory.internal.policy;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.adapter.security.ActorAuthenticationToken;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.inventory.application.exception.InventoryServiceError;
import com.inventory.application.exception.InventoryServiceException;
import com.inventory.application.security.InventoryScopeManifest;
import com.inventory.domain.aggregate.Location;
import com.inventory.domain.policy.InventoryLocationAccessPolicy;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;

@Component
public final class DefaultInventoryLocationAccessPolicy implements InventoryLocationAccessPolicy {

    private final ScopeHierarchyGraph hierarchyGraph;

    public DefaultInventoryLocationAccessPolicy(ScopeHierarchyGraph hierarchyGraph) {
        this.hierarchyGraph = Objects.requireNonNull(hierarchyGraph, "hierarchyGraph is required");
    }

    @Override
    public void requireAccess(String scopeKey, String scopeId, Location location) {
        if (location == null) {
            throw forbidden(scopeKey, scopeId);
        }
        ScopeBinding actorBinding = resolveActorBinding(scopeKey, scopeId);
        if (actorBinding == null) {
            throw forbidden(scopeKey, scopeId);
        }
        String resolvedScopeKey = actorBinding.scopeKey();
        if (hierarchyGraph.isRootScope(resolvedScopeKey)) {
            return;
        }
        boolean scopeEligible = hierarchyGraph.implies(
                resolvedScopeKey,
                InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY
        );
        if (!scopeEligible) {
            throw forbidden(resolvedScopeKey, actorBinding.scopeId());
        }
        String locationId = location.getId().getValue();
        String merchantId = location.getMerchantId().getValue();
        ScopeBinding locationBinding = new ScopeBinding(
                InventoryScopeManifest.FULFILLMENT_LOCATION_SCOPE_KEY,
                locationId
        );
        ScopeBinding merchantBinding = new ScopeBinding(
                MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId
        );
        List<ScopeBinding> ownerBindings = List.of(locationBinding, merchantBinding);
        if (!ownerBindings.contains(actorBinding)) {
            throw forbidden(resolvedScopeKey, actorBinding.scopeId());
        }
    }

    private static ScopeBinding resolveActorBinding(String scopeKey, String scopeId) {
        if (!isBlank(scopeKey) && !isBlank(scopeId)) {
            return new ScopeBinding(scopeKey, scopeId);
        }
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return null;
        }
        Authentication authentication = context.getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return null;
        }
        AuthenticatedActor actor = extractActor(authentication);
        if (actor == null) {
            return null;
        }
        AccessContext accessContext = actor.accessContext();
        if (accessContext == null) {
            return null;
        }
        String contextScopeKey = accessContext.scopeKey();
        String contextScopeId = accessContext.scopeId();
        if (isBlank(contextScopeKey) || isBlank(contextScopeId)) {
            return null;
        }
        return new ScopeBinding(contextScopeKey, contextScopeId);
    }

    private static AuthenticatedActor extractActor(Authentication authentication) {
        if (authentication instanceof ActorAuthenticationToken actorToken) {
            return actorToken.actor();
        }
        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedActor actor) {
            return actor;
        }
        return null;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static InventoryServiceException forbidden(String scopeKey, String scopeId) {
        String normalizedKey = isBlank(scopeKey) ? "UNKNOWN" : scopeKey;
        String normalizedId = isBlank(scopeId) ? "UNKNOWN" : scopeId;
        InventoryServiceError error = new InventoryServiceError.InventoryScopeForbidden(normalizedKey, normalizedId);
        return new InventoryServiceException(error);
    }
}

