package io.workflow.domain.definition;

import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.retry.RetryPolicy;
import io.workflow.domain.definition.dsl.ParallelScope;
import io.workflow.domain.definition.dsl.SequentialScope;
import io.workflow.domain.definition.dsl.WorkflowBuilder;
import io.workflow.domain.definition.dsl.WorkflowFragment;
import io.workflow.domain.definition.dsl.WorkflowHookContributor;
import io.workflow.domain.definition.model.CompensationDefinition;
import io.workflow.domain.definition.model.CompensationSpec;
import io.workflow.domain.definition.model.StepRef;
import io.workflow.domain.definition.model.TaskEffect;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.definition.model.WorkflowStepDescriptor;
import io.workflow.domain.definition.node.SequenceNode;
import io.workflow.domain.definition.node.TaskNode;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorkflowDefinitionModuleTest {

    private static final WorkflowStepDescriptor<String, String, String> CREATE_RESOURCE =
            WorkflowStepDescriptor.compensable("resource.create", String.class, String.class,
                    "resource.delete", String.class, (req, res) -> res);

    private static final WorkflowStepDescriptor<String, String, Void> ATTACH_TAG =
            WorkflowStepDescriptor.subsumed("resource.tag", String.class, String.class);

    private static final WorkflowStepDescriptor<String, String, Void> VERIFY_QUOTA =
            WorkflowStepDescriptor.assertion("quota.verify", String.class, String.class);

    @Test
    void buildsGraphWithParallelCompensationDependenciesAndSubsumedParent() {
        WorkflowBuilder<String> builder = WorkflowBuilder.create(new Workflow("provision", 1, 1), String.class);
        builder.step("verify", VERIFY_QUOTA).input(ctx -> ctx.input());
        StepRef<String> createRef = builder.step("create", CREATE_RESOURCE).input(ctx -> ctx.input());

        ParallelScope<String> wave = builder.parallel("enrich");
        wave.step("tag", ATTACH_TAG).undoneBy(createRef).input(ctx -> ctx.get(createRef));
        wave.step("secondary", CREATE_RESOURCE).input(ctx -> ctx.get(createRef));

        builder.delay("cooldown", Duration.ofSeconds(5));
        builder.waitFor("approval", "manual.approved", String.class, Duration.ofMinutes(10));

        WorkflowDefinition<String, String> definition = builder.returns(String.class, ctx -> ctx.get(createRef));

        TaskNode<?, ?, ?, ?> secondary = (TaskNode<?, ?, ?, ?>) definition.nodes().get("secondary");
        assertEquals(List.of("create"), secondary.compensation().orElseThrow().dependsOn());
        TaskNode<?, ?, ?, ?> tag = (TaskNode<?, ?, ?, ?>) definition.nodes().get("tag");
        assertEquals(Optional.of("create"), tag.subsumedByNodeId());
    }

    @Test
    void failsFastOnUnfinishedStepAndInvalidSubsumedParent() {
        WorkflowBuilder<String> unfinished = WorkflowBuilder.create(new Workflow("unfinished", 1, 1), String.class);
        unfinished.step("create", CREATE_RESOURCE);
        assertThrows(WorkflowDefinitionException.class, () -> unfinished.returns(String.class, ctx -> ctx.input()));

        WorkflowBuilder<String> missingParent = WorkflowBuilder.create(new Workflow("missing-parent", 1, 1), String.class);
        missingParent.step("tag", ATTACH_TAG).input(ctx -> ctx.input());
        assertThrows(WorkflowDefinitionException.class, () -> missingParent.returns(String.class, ctx -> ctx.input()));
    }

    @Test
    void supportsReusableFragmentsAndDeterministicHooks() {
        WorkflowFragment<String, String> fragment = scope -> scope.step("alloc", CREATE_RESOURCE).input(ctx -> ctx.input());

        WorkflowHookContributor<String> lateHook = new WorkflowHookContributor<>() {
            @Override public String workflowName() { return "hooked"; }
            @Override public String hookName() { return "post"; }
            @Override public int order() { return 20; }
            @Override public void contribute(SequentialScope<String> scope) {
                scope.step("audit", VERIFY_QUOTA).input(ctx -> ctx.input());
            }
        };
        WorkflowHookContributor<String> earlyHook = new WorkflowHookContributor<>() {
            @Override public String workflowName() { return "hooked"; }
            @Override public String hookName() { return "post"; }
            @Override public int order() { return 10; }
            @Override public void contribute(SequentialScope<String> scope) {
                scope.step("notify", CREATE_RESOURCE).input(ctx -> ctx.input());
            }
        };

        WorkflowBuilder<String> withHooks = WorkflowBuilder.create(
                new Workflow("hooked", 1, 1),
                String.class,
                List.of(lateHook, earlyHook)
        );
        StepRef<String> first = withHooks.run("primary", fragment);
        StepRef<String> second = withHooks.run("replica", fragment);
        withHooks.hook("post");
        WorkflowDefinition<String, String> defWithHooks = withHooks.returns(
                String.class,
                ctx -> ctx.get(first) + ":" + ctx.get(second)
        );

        assertTrue(defWithHooks.nodes().containsKey("primary.alloc"));
        assertTrue(defWithHooks.nodes().containsKey("replica.alloc"));
        assertTrue(defWithHooks.nodes().containsKey("hook.post.notify"));
        assertTrue(defWithHooks.nodes().containsKey("hook.post.audit"));
    }

    @Test
    void rejectsReservedPrefixAndCompensationCycles() {
        WorkflowBuilder<String> reserved = WorkflowBuilder.create(new Workflow("bad", 1, 1), String.class);
        reserved.step("comp:reserved", CREATE_RESOURCE).input(ctx -> ctx.input());
        assertThrows(WorkflowDefinitionException.class, () -> reserved.returns(String.class, ctx -> ctx.input()));

        CompensationDefinition<String, String, String> compA = new CompensationDefinition<>(
                "undoA", String.class, String.class, String.class, (q, r) -> r,
                List.of("b"), Duration.ofSeconds(5), RetryPolicy.DEFAULT
        );
        CompensationDefinition<String, String, String> compB = new CompensationDefinition<>(
                "undoB", String.class, String.class, String.class, (q, r) -> r,
                List.of("a"), Duration.ofSeconds(5), RetryPolicy.DEFAULT
        );
        TaskNode<String, String, String, String> taskA = new TaskNode<>(
                "a", String.class, String.class, String.class, "opA", Duration.ofSeconds(5),
                RetryPolicy.DEFAULT, TaskEffect.MUTATING, new CompensationSpec.Compensated<>(compA),
                Optional.empty(), ctx -> ctx.input()
        );
        TaskNode<String, String, String, String> taskB = new TaskNode<>(
                "b", String.class, String.class, String.class, "opB", Duration.ofSeconds(5),
                RetryPolicy.DEFAULT, TaskEffect.MUTATING, new CompensationSpec.Compensated<>(compB),
                Optional.empty(), ctx -> ctx.input()
        );
        SequenceNode<String> root = new SequenceNode<>("root", String.class, Optional.empty(), List.of(taskA, taskB));
        assertThrows(WorkflowDefinitionException.class, () ->
                WorkflowDefinition.of("cycle", 1, String.class, String.class, root, "b")
        );
    }
}
