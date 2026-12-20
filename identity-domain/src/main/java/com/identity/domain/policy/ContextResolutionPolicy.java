package com.identity.domain.policy;

import java.util.List;
import java.util.Optional;

public final class ContextResolutionPolicy {

    private ContextResolutionPolicy() {
    }

    public static <T> Optional<T> resolveSingle(List<T> availableContexts) {
        if (availableContexts == null || availableContexts.size() != 1) {
            return Optional.empty();
        }
        T single = availableContexts.getFirst();
        return Optional.ofNullable(single);
    }

    public static boolean requiresSelection(int distinctContextCount) {
        return distinctContextCount > 1;
    }
}
