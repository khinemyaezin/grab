package io.workflow.domain.definition.dsl;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.identity.WorkflowUnit;
import io.workflow.domain.definition.model.StepContext;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.definition.node.SequenceNode;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

public final class WorkflowBuilder<I> implements WorkflowScope<I> {

    private final Workflow identity;
    private final Class<I> inputType;
    private final GroupScope<I> rootGroup;
    private final Set<String> pendingSteps = new LinkedHashSet<>();

    private WorkflowBuilder(
            Workflow identity,
            Class<I> inputType,
            List<? extends WorkflowHookContributor<I>> hookContributors
    ) {
        this.identity = Objects.requireNonNull(identity, "identity");
        this.inputType = Objects.requireNonNull(inputType, "inputType");
        List<WorkflowHookContributor<I>> hooks = List.copyOf(Objects.requireNonNull(hookContributors, "hookContributors"));
        this.rootGroup = new GroupScope<>(identity.name() + ".root", "", inputType, identity.name(), hooks, pendingSteps);
    }

    public static <I> WorkflowBuilder<I> create(Workflow identity, Class<I> inputType) {
        return create(identity, inputType, List.of());
    }

    public static <I> WorkflowBuilder<I> create(
            Workflow identity,
            Class<I> inputType,
            List<? extends WorkflowHookContributor<I>> hookContributors
    ) {
        return new WorkflowBuilder<>(identity, inputType, hookContributors);
    }

    @Override
    public <Q, R, C> StepSpec<I, Q, R, C> step(String id, WorkflowStepDescriptor<Q, R, C> descriptor) {
        return rootGroup.step(id, descriptor);
    }

    public ParallelScope<I> parallel(String id) {
        return rootGroup.parallel(id);
    }

    @Override
    public SequentialScope<I> group(String id) {
        return rootGroup.group(id);
    }

    public WorkflowBuilder<I> hook(String hookName) {
        rootGroup.hook(hookName);
        return this;
    }

    public <O> StepRef<O> run(String prefix, WorkflowFragment<I, O> fragment) {
        return rootGroup.run(prefix, fragment);
    }

    @Override
    public <O> StepRef<O> map(String id, Class<O> outputType, Function<? super StepContext<I>, ? extends O> mapper) {
        return rootGroup.map(id, outputType, mapper);
    }

    @Override
    public <P> StepRef<P> waitFor(String id, String signalType, Class<P> payloadType, Duration timeout) {
        return rootGroup.waitFor(id, signalType, payloadType, timeout);
    }

    @Override
    public <P> StepRef<P> waitFor(
            String id,
            String signalType,
            Class<P> payloadType,
            Duration timeout,
            Predicate<? super StepContext<I>> condition
    ) {
        return rootGroup.waitFor(id, signalType, payloadType, timeout, condition);
    }

    @Override
    public StepRef<WorkflowUnit> delay(String id, Duration delay) {
        return rootGroup.delay(id, delay);
    }

    @Override
    public StepRef<WorkflowUnit> delay(String id, Duration delay, Predicate<? super StepContext<I>> condition) {
        return rootGroup.delay(id, delay, condition);
    }

    public <O> WorkflowDefinition<I, O> returns(
            Class<O> outputType,
            Function<? super StepContext<I>, ? extends O> resultMapper
    ) {
        Objects.requireNonNull(outputType, "outputType");
        Objects.requireNonNull(resultMapper, "resultMapper");
        if (!pendingSteps.isEmpty()) {
            String unfinished = String.join(", ", pendingSteps);
            throw new WorkflowDefinitionException("Unfinished step builders missing .input(...): " + unfinished);
        }
        String resultNodeId = identity.name() + ".result";
        rootGroup.map(resultNodeId, outputType, resultMapper);
        List<String> compensableHistory = new ArrayList<>();
        SequenceNode<I> rootNode = rootGroup.materializeRoot(compensableHistory);
        return WorkflowDefinition.of(identity, inputType, outputType, rootNode, resultNodeId);
    }
}
