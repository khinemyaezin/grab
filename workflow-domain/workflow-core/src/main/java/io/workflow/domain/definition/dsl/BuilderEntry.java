package io.workflow.domain.definition.dsl;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.model.CompensationSpec;
import io.workflow.domain.definition.model.DescriptorCompensation;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowOperation;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.definition.node.DelayNode;
import io.workflow.domain.definition.node.MapNode;
import io.workflow.domain.definition.node.TaskNode;
import io.workflow.domain.definition.node.WaitForSignalNode;
import io.workflow.domain.definition.node.WorkflowNode;

import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Predicate;

sealed interface BuilderEntry<I> permits
        BuilderEntry.StepEntry,
        BuilderEntry.MapEntry,
        BuilderEntry.WaitEntry,
        BuilderEntry.DelayEntry,
        GroupScope,
        WaveScope {

    WorkflowNode materialize(List<String> priorCompensableTasks, List<String> addedCompensableTasks);

    record StepEntry<I, Q, R, C>(
            String id,
            Class<I> workflowInputType,
            WorkflowStepDescriptor<Q, R, C> descriptor,
            Predicate<? super StepContext<I>> condition,
            StepRef<?> subsumedByParent,
            Duration timeout,
            RetryPolicy retryPolicy,
            Duration compensationTimeout,
            RetryPolicy compensationRetryPolicy,
            Function<? super StepContext<I>, ? extends Q> requestMapper
    ) implements BuilderEntry<I> {

        @Override
        public WorkflowNode materialize(List<String> priorCompensableTasks, List<String> addedCompensableTasks) {
            WorkflowOperation<Q, R> operation = descriptor.operation();
            DescriptorCompensation<Q, R, C> comp = descriptor.compensation();
            if (comp instanceof DescriptorCompensation.Subsumed<?, ?>) {
                if (subsumedByParent == null) {
                    throw new WorkflowDefinitionException(
                            "Step '" + id + "' uses SUBSUMED_BY_PARENT mode and requires .undoneBy(parentRef)"
                    );
                }
                String parentNodeId = subsumedByParent.nodeId();
                if (!priorCompensableTasks.contains(parentNodeId)) {
                    throw new WorkflowDefinitionException(
                            "Step '" + id + "' references parent '" + parentNodeId
                                    + "' which is not an earlier compensable step"
                    );
                }
                CompensationSpec<Q, R, Void> spec = new CompensationSpec.SubsumedByParent<>(parentNodeId);
                return new TaskNode<>(
                        id,
                        workflowInputType,
                        operation.requestType(),
                        operation.resultType(),
                        operation.name(),
                        timeout,
                        retryPolicy,
                        operation.effect(),
                        spec,
                        Optional.ofNullable(condition),
                        requestMapper
                );
            }
            if (subsumedByParent != null) {
                throw new WorkflowDefinitionException(
                        "Step '" + id + "' is not SUBSUMED_BY_PARENT and cannot call .undoneBy(...)"
                );
            }
            if (comp instanceof DescriptorCompensation.Compensable<Q, R, C> compensable) {
                Duration effectiveTimeout = compensationTimeout != null ? compensationTimeout : compensable.timeout();
                RetryPolicy effectiveRetry = compensationRetryPolicy != null ? compensationRetryPolicy : compensable.retryPolicy();
                CompensationDefinition<Q, R, C> definition = new CompensationDefinition<>(
                        compensable.operation(),
                        operation.requestType(),
                        operation.resultType(),
                        compensable.inputType(),
                        compensable.inputMapper(),
                        List.copyOf(priorCompensableTasks),
                        effectiveTimeout,
                        effectiveRetry
                );
                addedCompensableTasks.add(id);
                CompensationSpec<Q, R, C> spec = new CompensationSpec.Compensated<>(definition);
                return new TaskNode<>(
                        id,
                        workflowInputType,
                        operation.requestType(),
                        operation.resultType(),
                        operation.name(),
                        timeout,
                        retryPolicy,
                        operation.effect(),
                        spec,
                        Optional.ofNullable(condition),
                        requestMapper
                );
            }
            CompensationSpec<Q, R, Void> spec = comp instanceof DescriptorCompensation.ReadOnly<?, ?>
                    ? new CompensationSpec.ReadOnly<>()
                    : new CompensationSpec.Irreversible<>();
            return new TaskNode<>(
                    id,
                    workflowInputType,
                    operation.requestType(),
                    operation.resultType(),
                    operation.name(),
                    timeout,
                    retryPolicy,
                    operation.effect(),
                    spec,
                    Optional.ofNullable(condition),
                    requestMapper
            );
        }
    }

    record MapEntry<I, O>(
            String id,
            Class<I> inputType,
            Class<O> outputType,
            Function<? super StepContext<I>, ? extends O> mapper
    ) implements BuilderEntry<I> {

        @Override
        public WorkflowNode materialize(List<String> priorCompensableTasks, List<String> addedCompensableTasks) {
            return new MapNode<>(id, inputType, outputType, mapper);
        }
    }

    record WaitEntry<I, P>(
            String id,
            Class<I> inputType,
            String signalType,
            Class<P> payloadType,
            Duration timeout,
            Predicate<? super StepContext<I>> condition
    ) implements BuilderEntry<I> {

        @Override
        public WorkflowNode materialize(List<String> priorCompensableTasks, List<String> addedCompensableTasks) {
            return new WaitForSignalNode<>(id, inputType, signalType, payloadType, timeout, Optional.ofNullable(condition));
        }
    }

    record DelayEntry<I>(
            String id,
            Class<I> inputType,
            Duration delay,
            Predicate<? super StepContext<I>> condition
    ) implements BuilderEntry<I> {

        @Override
        public WorkflowNode materialize(List<String> priorCompensableTasks, List<String> addedCompensableTasks) {
            return new DelayNode<>(id, inputType, delay, Optional.ofNullable(condition));
        }
    }
}
