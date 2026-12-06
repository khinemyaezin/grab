package io.workflow.domain.definition.node;

import io.workflow.domain.definition.model.StepContext;

import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;

public interface ConditionalNode<I> {

    Optional<Predicate<? super StepContext<I>>> condition();

    default boolean hasCondition() {
        return condition().isPresent();
    }

    @SuppressWarnings("unchecked")
    default boolean shouldRun(StepContext<?> context) {
        Objects.requireNonNull(context, "context");
        Optional<Predicate<? super StepContext<I>>> predicate = condition();
        if (predicate.isEmpty()) {
            return true;
        }
        StepContext<I> typedContext = (StepContext<I>) context;
        return predicate.orElseThrow().test(typedContext);
    }
}
