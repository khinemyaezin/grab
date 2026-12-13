package com.grab.security.core.scope;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public sealed interface ScopeTargetResolution permits
        ScopeTargetResolution.Owned,
        ScopeTargetResolution.NotFound,
        ScopeTargetResolution.Unresolvable {

    record Owned(ScopeBinding leafBinding, List<ScopeBinding> ancestorBindings) implements ScopeTargetResolution {

        public Owned {
            Objects.requireNonNull(leafBinding, "leafBinding is required");
            Objects.requireNonNull(ancestorBindings, "ancestorBindings are required");
            ancestorBindings = List.copyOf(ancestorBindings);
        }

        public static Owned of(ScopeBinding leafBinding, ScopeBinding... ancestors) {
            List<ScopeBinding> ancestorList = List.of(ancestors);
            return new Owned(leafBinding, ancestorList);
        }

        public List<ScopeBinding> allBindings() {
            int capacity = 1 + ancestorBindings.size();
            List<ScopeBinding> all = new ArrayList<>(capacity);
            all.add(leafBinding);
            all.addAll(ancestorBindings);
            return List.copyOf(all);
        }
    }

    record NotFound() implements ScopeTargetResolution {
    }

    record Unresolvable(String reason) implements ScopeTargetResolution {

        public Unresolvable {
            Objects.requireNonNull(reason, "reason is required");
            String trimmed = reason.trim();
            if (trimmed.isEmpty()) {
                throw new IllegalArgumentException("reason must not be blank");
            }
            reason = trimmed;
        }
    }
}
