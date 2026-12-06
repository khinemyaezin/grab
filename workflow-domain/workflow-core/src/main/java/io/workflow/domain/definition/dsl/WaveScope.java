package io.workflow.domain.definition.dsl;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.definition.node.ParallelNode;
import io.workflow.domain.definition.node.WorkflowNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

final class WaveScope<I> implements ParallelScope<I>, BuilderEntry<I> {

    private final String id;
    private final String idPrefix;
    private final Class<I> inputType;
    private final String workflowName;
    private final List<WorkflowHookContributor<I>> hookContributors;
    private final Set<String> pendingSteps;
    private final List<BuilderEntry<I>> branches = new ArrayList<>();
    private Predicate<? super StepContext<I>> condition;

    WaveScope(
            String id,
            String idPrefix,
            Class<I> inputType,
            String workflowName,
            List<WorkflowHookContributor<I>> hookContributors,
            Set<String> pendingSteps
    ) {
        this.id = WorkflowPreconditions.requireNonBlank(id, "id");
        this.idPrefix = idPrefix;
        this.inputType = inputType;
        this.workflowName = workflowName;
        this.hookContributors = hookContributors;
        this.pendingSteps = pendingSteps;
    }

    @Override
    public ParallelScope<I> when(Predicate<? super StepContext<I>> condition) {
        this.condition = Objects.requireNonNull(condition, "condition");
        return this;
    }

    @Override
    public <Q, R, C> StepSpec<I, Q, R, C> step(String stepId, WorkflowStepDescriptor<Q, R, C> descriptor) {
        String qualifiedId = GroupScope.qualify(idPrefix, stepId);
        return new StepSpec<>(qualifiedId, inputType, descriptor, branches, pendingSteps);
    }

    @Override
    public SequentialScope<I> group(String groupId) {
        String qualifiedId = GroupScope.qualify(idPrefix, groupId);
        GroupScope<I> nested = new GroupScope<>(qualifiedId, idPrefix, inputType, workflowName, hookContributors, pendingSteps);
        branches.add(nested);
        return nested;
    }

    @Override
    public <O> StepRef<O> map(
            String mapId,
            Class<O> outputType,
            Function<? super StepContext<I>, ? extends O> mapper
    ) {
        String qualifiedId = GroupScope.qualify(idPrefix, mapId);
        BuilderEntry.MapEntry<I, O> entry = new BuilderEntry.MapEntry<>(qualifiedId, inputType, outputType, mapper);
        branches.add(entry);
        return new StepRef<>(qualifiedId, outputType);
    }

    @Override
    public <P> StepRef<P> waitFor(String waitId, String signalType, Class<P> payloadType, Duration timeout) {
        return waitFor(waitId, signalType, payloadType, timeout, null);
    }

    @Override
    public <P> StepRef<P> waitFor(
            String waitId,
            String signalType,
            Class<P> payloadType,
            Duration timeout,
            Predicate<? super StepContext<I>> waitCondition
    ) {
        String qualifiedId = GroupScope.qualify(idPrefix, waitId);
        BuilderEntry.WaitEntry<I, P> entry = new BuilderEntry.WaitEntry<>(
                qualifiedId, inputType, signalType, payloadType, timeout, waitCondition
        );
        branches.add(entry);
        return new StepRef<>(qualifiedId, payloadType);
    }

    @Override
    public StepRef<WorkflowUnit> delay(String delayId, Duration delay) {
        return delay(delayId, delay, null);
    }

    @Override
    public StepRef<WorkflowUnit> delay(
            String delayId,
            Duration delay,
            Predicate<? super StepContext<I>> delayCondition
    ) {
        String qualifiedId = GroupScope.qualify(idPrefix, delayId);
        BuilderEntry.DelayEntry<I> entry = new BuilderEntry.DelayEntry<>(qualifiedId, inputType, delay, delayCondition);
        branches.add(entry);
        return new StepRef<>(qualifiedId, WorkflowUnit.class);
    }

    @Override
    public WorkflowNode materialize(List<String> priorCompensableTasks, List<String> addedCompensableTasks) {
        if (branches.isEmpty()) {
            throw new WorkflowDefinitionException("Parallel wave '" + id + "' must contain at least one branch");
        }
        List<String> snapshotPrior = List.copyOf(priorCompensableTasks);
        List<WorkflowNode> materializedBranches = new ArrayList<>();
        for (BuilderEntry<I> branch : branches) {
            List<String> branchAdded = new ArrayList<>();
            WorkflowNode branchNode = branch.materialize(snapshotPrior, branchAdded);
            materializedBranches.add(branchNode);
            addedCompensableTasks.addAll(branchAdded);
        }
        return new ParallelNode<>(id, inputType, Optional.ofNullable(condition), materializedBranches);
    }
}
