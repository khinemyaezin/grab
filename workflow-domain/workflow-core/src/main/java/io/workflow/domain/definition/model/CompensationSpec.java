package io.workflow.domain.definition.model;

import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.util.Objects;
import java.util.Optional;

public sealed interface CompensationSpec<Q, R, C> permits
        CompensationSpec.ReadOnly,
        CompensationSpec.Irreversible,
        CompensationSpec.SubsumedByParent,
        CompensationSpec.Compensated {

    TaskCompensationMode mode();

    default Optional<CompensationDefinition<Q, R, C>> definition() {
        return Optional.empty();
    }

    default Optional<String> subsumedByNodeId() {
        return Optional.empty();
    }

    record ReadOnly<Q, R>() implements CompensationSpec<Q, R, Void> {

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.READ_ONLY;
        }
    }

    record Irreversible<Q, R>() implements CompensationSpec<Q, R, Void> {

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.IRREVERSIBLE;
        }
    }

    record SubsumedByParent<Q, R>(String parentNodeId) implements CompensationSpec<Q, R, Void> {

        public SubsumedByParent {
            parentNodeId = WorkflowPreconditions.requireNonBlank(parentNodeId, "parentNodeId");
        }

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.SUBSUMED_BY_PARENT;
        }

        @Override
        public Optional<String> subsumedByNodeId() {
            return Optional.of(parentNodeId);
        }
    }

    record Compensated<Q, R, C>(
            CompensationDefinition<Q, R, C> compensationDefinition
    ) implements CompensationSpec<Q, R, C> {

        public Compensated {
            compensationDefinition = Objects.requireNonNull(compensationDefinition, "compensationDefinition");
        }

        @Override
        public TaskCompensationMode mode() {
            return TaskCompensationMode.COMPENSATED;
        }

        @Override
        public Optional<CompensationDefinition<Q, R, C>> definition() {
            return Optional.of(compensationDefinition);
        }
    }
}
