package io.workflow.domain.definition.dsl;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.core.validation.WorkflowPreconditions;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.definition.node.SequenceNode;
import io.workflow.domain.definition.node.WorkflowNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

final class GroupScope<I> implements SequentialScope<I>, BuilderEntry<I> {

    private final String id;
    private final String idPrefix;
    private final Class<I> inputType;
    private final String workflowName;
    private final List<WorkflowHookContributor<I>> hookContributors;
    private final Set<String> pendingSteps;
    private final List<BuilderEntry<I>> entries = new ArrayList<>();
    private Predicate<? super StepContext<I>> condition;

    GroupScope(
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
    public SequentialScope<I> when(Predicate<? super StepContext<I>> condition) {
        this.condition = Objects.requireNonNull(condition, "condition");
        return this;
    }

    @Override
    public <Q, R, C> StepSpec<I, Q, R, C> step(String stepId, WorkflowStepDescriptor<Q, R, C> descriptor) {
        String qualifiedId = qualify(idPrefix, stepId);
        return new StepSpec<>(qualifiedId, inputType, descriptor, entries, pendingSteps);
    }

    @Override
    public ParallelScope<I> parallel(String waveId) {
        String qualifiedId = qualify(idPrefix, waveId);
        WaveScope<I> wave = new WaveScope<>(qualifiedId, idPrefix, inputType, workflowName, hookContributors, pendingSteps);
        entries.add(wave);
        return wave;
    }

    @Override
    public SequentialScope<I> group(String groupId) {
        String qualifiedId = qualify(idPrefix, groupId);
        GroupScope<I> nested = new GroupScope<>(qualifiedId, idPrefix, inputType, workflowName, hookContributors, pendingSteps);
        entries.add(nested);
        return nested;
    }

    @Override
    public SequentialScope<I> hook(String hookName) {
        String validHookName = WorkflowPreconditions.requireNonBlank(hookName, "hookName");
        List<WorkflowHookContributor<I>> matching = new ArrayList<>();
        for (WorkflowHookContributor<I> contributor : hookContributors) {
            boolean matches = workflowName.equals(contributor.workflowName())
                    && validHookName.equals(contributor.hookName());
            if (matches) {
                matching.add(contributor);
            }
        }
        if (matching.isEmpty()) {
            return this;
        }
        Comparator<WorkflowHookContributor<I>> deterministicOrder = Comparator
                .comparingInt((WorkflowHookContributor<I> contributor) -> contributor.order())
                .thenComparing(contributor -> contributor.getClass().getName());
        matching.sort(deterministicOrder);
        String hookGroupId = qualify(idPrefix, "hook." + validHookName);
        String hookPrefix = hookGroupId + ".";
        GroupScope<I> hookGroup = new GroupScope<>(
                hookGroupId, hookPrefix, inputType, workflowName, hookContributors, pendingSteps
        );
        for (WorkflowHookContributor<I> contributor : matching) {
            contributor.contribute(hookGroup);
        }
        if (!hookGroup.entries.isEmpty()) {
            entries.add(hookGroup);
        }
        return this;
    }

    @Override
    public <O> StepRef<O> run(String prefix, WorkflowFragment<I, O> fragment) {
        String validPrefix = WorkflowPreconditions.requireNonBlank(prefix, "prefix");
        Objects.requireNonNull(fragment, "fragment");
        String fragmentGroupId = qualify(idPrefix, validPrefix);
        String nextPrefix = fragmentGroupId + ".";
        GroupScope<I> fragmentGroup = new GroupScope<>(
                fragmentGroupId, nextPrefix, inputType, workflowName, hookContributors, pendingSteps
        );
        StepRef<O> resultRef = fragment.compose(fragmentGroup);
        entries.add(fragmentGroup);
        return resultRef;
    }

    @Override
    public <O> StepRef<O> map(
            String mapId,
            Class<O> outputType,
            Function<? super StepContext<I>, ? extends O> mapper
    ) {
        String qualifiedId = qualify(idPrefix, mapId);
        BuilderEntry.MapEntry<I, O> entry = new BuilderEntry.MapEntry<>(qualifiedId, inputType, outputType, mapper);
        entries.add(entry);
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
        String qualifiedId = qualify(idPrefix, waitId);
        BuilderEntry.WaitEntry<I, P> entry = new BuilderEntry.WaitEntry<>(
                qualifiedId, inputType, signalType, payloadType, timeout, waitCondition
        );
        entries.add(entry);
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
        String qualifiedId = qualify(idPrefix, delayId);
        BuilderEntry.DelayEntry<I> entry = new BuilderEntry.DelayEntry<>(qualifiedId, inputType, delay, delayCondition);
        entries.add(entry);
        return new StepRef<>(qualifiedId, WorkflowUnit.class);
    }

    SequenceNode<I> materializeRoot(List<String> compensableHistory) {
        List<String> added = new ArrayList<>();
        SequenceNode<I> node = materializeSequence(compensableHistory, added);
        compensableHistory.addAll(added);
        return node;
    }

    @Override
    public WorkflowNode materialize(List<String> priorCompensableTasks, List<String> addedCompensableTasks) {
        return materializeSequence(priorCompensableTasks, addedCompensableTasks);
    }

    private SequenceNode<I> materializeSequence(
            List<String> priorCompensableTasks,
            List<String> addedCompensableTasks
    ) {
        if (entries.isEmpty()) {
            throw new WorkflowDefinitionException("Group '" + id + "' must contain at least one step");
        }
        List<String> runningHistory = new ArrayList<>(priorCompensableTasks);
        List<WorkflowNode> children = new ArrayList<>();
        for (BuilderEntry<I> entry : entries) {
            List<String> stepAdded = new ArrayList<>();
            WorkflowNode child = entry.materialize(runningHistory, stepAdded);
            children.add(child);
            for (String taskId : stepAdded) {
                if (!runningHistory.contains(taskId)) {
                    runningHistory.add(taskId);
                }
                if (!addedCompensableTasks.contains(taskId)) {
                    addedCompensableTasks.add(taskId);
                }
            }
        }
        return new SequenceNode<>(id, inputType, Optional.ofNullable(condition), children);
    }

    static String qualify(String prefix, String rawId) {
        String valid = WorkflowPreconditions.requireNonBlank(rawId, "id");
        if (prefix == null || prefix.isEmpty()) {
            return valid;
        }
        return prefix + valid;
    }
}
