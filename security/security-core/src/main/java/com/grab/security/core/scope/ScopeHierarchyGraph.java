package com.grab.security.core.scope;

import com.grab.security.core.ScopeDeclaration;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

public final class ScopeHierarchyGraph {

    public static final String ROOT_SCOPE_KEY = "global";

    private static final ScopeHierarchyGraph EMPTY = new ScopeHierarchyGraph(Map.of());

    private final Map<String, String> parentByKey;
    private final Set<String> effectiveKeys;
    private final Map<String, Set<String>> impliedByScope;

    private ScopeHierarchyGraph(Map<String, String> parentByKey) {
        Map<String, String> copiedParents = new LinkedHashMap<>(parentByKey);
        this.parentByKey = Collections.unmodifiableMap(copiedParents);
        this.effectiveKeys = computeEffectiveKeys(this.parentByKey);
        this.impliedByScope = computeImpliedByScope(this.parentByKey, this.effectiveKeys);
    }

    public static ScopeHierarchyGraph empty() {
        return EMPTY;
    }

    public static ScopeHierarchyGraph fromDeclarations(Collection<ScopeDeclaration> declarations) {
        Objects.requireNonNull(declarations, "scope declarations are required");
        Map<String, String> seenParents = new LinkedHashMap<>();
        Map<String, String> activeParents = new LinkedHashMap<>();
        for (ScopeDeclaration declaration : declarations) {
            Objects.requireNonNull(declaration, "scope declaration is required");
            String rawScopeKey = declaration.scopeKey();
            String scopeKey = requireNonBlankKey(rawScopeKey);
            if (ROOT_SCOPE_KEY.equals(scopeKey)) {
                throw new IllegalArgumentException("scope declaration cannot redefine root key: " + ROOT_SCOPE_KEY);
            }
            String rawParentKey = declaration.parentScopeKey();
            String parentScopeKey = normalizeNullable(rawParentKey);
            if (scopeKey.equals(parentScopeKey)) {
                throw new IllegalArgumentException("scope cannot be its own parent: " + scopeKey);
            }
            if (seenParents.containsKey(scopeKey)) {
                String existingParent = seenParents.get(scopeKey);
                if (!Objects.equals(existingParent, parentScopeKey)) {
                    throw new IllegalArgumentException("scope parent conflict: " + scopeKey);
                }
            }
            seenParents.put(scopeKey, parentScopeKey);
            ScopeDeclaration.Lifecycle lifecycle = declaration.lifecycle();
            if (lifecycle != ScopeDeclaration.Lifecycle.RETIRED) {
                activeParents.put(scopeKey, parentScopeKey);
            }
        }
        Set<String> activeKeys = activeParents.keySet();
        for (String key : activeKeys) {
            if (hasCycle(key, activeParents)) {
                throw new IllegalArgumentException("scope hierarchy contains a cycle: " + key);
            }
        }
        return new ScopeHierarchyGraph(activeParents);
    }

    public Set<String> impliedScopeKeys(String actorScopeKey) {
        String normalized = normalizeNullable(actorScopeKey);
        if (normalized == null) {
            return Set.of();
        }
        if (!isEffective(normalized)) {
            return Set.of();
        }
        Set<String> implied = impliedByScope.get(normalized);
        if (implied == null) {
            return Set.of();
        }
        return implied;
    }

    public boolean implies(String actorScopeKey, String targetScopeKey) {
        String normalizedActor = normalizeNullable(actorScopeKey);
        String normalizedTarget = normalizeNullable(targetScopeKey);
        if (normalizedActor == null || normalizedTarget == null) {
            return false;
        }
        Set<String> implied = impliedScopeKeys(normalizedActor);
        return implied.contains(normalizedTarget);
    }

    public boolean isRootScope(String scopeKey) {
        String normalized = normalizeNullable(scopeKey);
        return ROOT_SCOPE_KEY.equals(normalized);
    }

    public boolean isRegistered(String scopeKey) {
        String normalized = normalizeNullable(scopeKey);
        if (normalized == null) {
            return false;
        }
        if (ROOT_SCOPE_KEY.equals(normalized)) {
            return true;
        }
        return parentByKey.containsKey(normalized);
    }

    public boolean isEffective(String scopeKey) {
        String normalized = normalizeNullable(scopeKey);
        if (normalized == null) {
            return false;
        }
        if (ROOT_SCOPE_KEY.equals(normalized)) {
            return true;
        }
        return effectiveKeys.contains(normalized);
    }

    private static Set<String> computeEffectiveKeys(Map<String, String> parentByKey) {
        Set<String> effective = new LinkedHashSet<>();
        Set<String> keys = parentByKey.keySet();
        for (String key : keys) {
            if (isEffectiveChain(key, parentByKey)) {
                effective.add(key);
            }
        }
        return Set.copyOf(effective);
    }

    private static boolean isEffectiveChain(String key, Map<String, String> parentByKey) {
        Set<String> visited = new LinkedHashSet<>();
        String current = key;
        while (current != null && !ROOT_SCOPE_KEY.equals(current)) {
            boolean newlyVisited = visited.add(current);
            boolean registered = parentByKey.containsKey(current);
            if (!newlyVisited || !registered) {
                return false;
            }
            current = parentByKey.get(current);
        }
        return true;
    }

    private static Map<String, Set<String>> computeImpliedByScope(
            Map<String, String> parentByKey,
            Set<String> effectiveKeys
    ) {
        Map<String, Set<String>> builderMap = new LinkedHashMap<>();
        Set<String> rootImplied = new LinkedHashSet<>();
        rootImplied.add(ROOT_SCOPE_KEY);
        rootImplied.addAll(effectiveKeys);
        Set<String> immutableRootImplied = Set.copyOf(rootImplied);
        builderMap.put(ROOT_SCOPE_KEY, immutableRootImplied);

        Map<String, Set<String>> mutableByScope = new LinkedHashMap<>();
        for (String key : effectiveKeys) {
            Set<String> descendants = new LinkedHashSet<>();
            mutableByScope.put(key, descendants);
        }
        for (String target : effectiveKeys) {
            Set<String> visited = new LinkedHashSet<>();
            String current = target;
            while (current != null && !ROOT_SCOPE_KEY.equals(current)) {
                if (!visited.add(current)) {
                    break;
                }
                Set<String> descendants = mutableByScope.get(current);
                if (descendants != null) {
                    descendants.add(target);
                }
                current = parentByKey.get(current);
            }
        }
        Set<Map.Entry<String, Set<String>>> entries = mutableByScope.entrySet();
        for (Map.Entry<String, Set<String>> entry : entries) {
            String key = entry.getKey();
            Set<String> implied = Set.copyOf(entry.getValue());
            builderMap.put(key, implied);
        }
        return Collections.unmodifiableMap(builderMap);
    }

    private static boolean hasCycle(String startKey, Map<String, String> parents) {
        Set<String> visited = new LinkedHashSet<>();
        String current = startKey;
        while (current != null) {
            if (!visited.add(current)) {
                return true;
            }
            current = parents.get(current);
        }
        return false;
    }

    private static String requireNonBlankKey(String scopeKey) {
        String normalized = normalizeNullable(scopeKey);
        if (normalized == null) {
            throw new IllegalArgumentException("scope key must not be blank");
        }
        return normalized;
    }

    private static String normalizeNullable(String rawValue) {
        if (rawValue == null) {
            return null;
        }
        String trimmed = rawValue.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        return trimmed.toLowerCase(Locale.ROOT);
    }
}
