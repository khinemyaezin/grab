package com.grab.service.account.identity.internal.adapter.outbound;

import com.grab.security.core.scope.ScopeBinding;
import com.grab.security.core.scope.ScopeTargetResolution;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public final class ScopeOwnershipAdapter implements ScopeOwnershipPort {

    private final Map<String, ScopeTargetResolver> resolversByResourceType;

    public ScopeOwnershipAdapter(List<ScopeTargetResolver> resolvers) {
        Map<String, ScopeTargetResolver> indexed = new LinkedHashMap<>();
        if (resolvers != null) {
            for (ScopeTargetResolver resolver : resolvers) {
                if (resolver == null) {
                    continue;
                }
                String resourceType = normalizeKey(resolver.resourceType());
                if (resourceType != null) {
                    indexed.put(resourceType, resolver);
                }
            }
        }
        this.resolversByResourceType = Map.copyOf(indexed);
    }

    @Override
    public boolean isResourceOwnedByScope(
            String actorScopeKey,
            String actorScopeId,
            String targetScopeKey,
            String targetScopeId
    ) {
        String normalizedActorKey = normalizeKey(actorScopeKey);
        String normalizedTargetKey = normalizeKey(targetScopeKey);
        String normalizedActorId = normalizeId(actorScopeId);
        String normalizedTargetId = normalizeId(targetScopeId);
        if (normalizedActorKey == null
                || normalizedTargetKey == null
                || normalizedActorId == null
                || normalizedTargetId == null) {
            return false;
        }
        if (normalizedActorKey.equals(normalizedTargetKey)) {
            return normalizedActorId.equals(normalizedTargetId);
        }
        ScopeTargetResolver resolver = resolversByResourceType.get(normalizedTargetKey);
        if (resolver == null) {
            return false;
        }
        ScopeTargetResolution resolution = resolver.resolve(normalizedTargetId);
        if (!(resolution instanceof ScopeTargetResolution.Owned owned)) {
            return false;
        }
        ScopeBinding actorBinding = new ScopeBinding(normalizedActorKey, normalizedActorId);
        List<ScopeBinding> allBindings = owned.allBindings();
        return allBindings.contains(actorBinding);
    }

    private static String normalizeKey(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim().toLowerCase(Locale.ROOT);
    }

    private static String normalizeId(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
