package com.grab.service.authorizationserver.domain.policy;

import java.util.List;
import java.util.Optional;

public final class ContextSelectionPolicy {

    private ContextSelectionPolicy() {
    }

    public static <T> Decision<T> decide(List<T> availableContexts) {
        if (availableContexts == null || availableContexts.isEmpty()) {
            return Decision.onboarding();
        }
        if (availableContexts.size() == 1) {
            T single = availableContexts.getFirst();
            return Decision.autoSelect(single);
        }
        return Decision.promptSelection();
    }

    public enum Outcome {
        ONBOARDING,
        AUTO_SELECT,
        PROMPT_SELECTION
    }

    public record Decision<T>(Outcome outcome, Optional<T> selectedContext) {
        public static <T> Decision<T> onboarding() {
            return new Decision<>(Outcome.ONBOARDING, Optional.empty());
        }

        public static <T> Decision<T> autoSelect(T context) {
            return new Decision<>(Outcome.AUTO_SELECT, Optional.of(context));
        }

        public static <T> Decision<T> promptSelection() {
            return new Decision<>(Outcome.PROMPT_SELECTION, Optional.empty());
        }
    }
}
