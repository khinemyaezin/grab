package com.grab.service.workflow.internal.adapter.outbound.notification;

import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.create.CreateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductInput;
import com.grab.service.contract.event.workflow.sellableproduct.update.UpdateSellableProductStepDescriptors;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantInput;
import com.grab.service.contract.event.workflow.sellableproduct.updatevariant.UpdateProductVariantStepDescriptors;
import com.grab.service.workflow.internal.definition.sellableproduct.create.CreateSellableProductNotificationMapper;
import com.grab.service.workflow.internal.definition.sellableproduct.update.UpdateSellableProductNotificationMapper;
import com.grab.service.workflow.internal.definition.sellableproduct.updatevariant.UpdateProductVariantNotificationMapper;
import com.tngtech.archunit.core.domain.JavaClass;
import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import io.workflow.domain.core.identity.Workflow;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.core.status.NodeExecutionStatus;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.engine.state.NodeAttempt;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.registry.WorkflowDefinitionProvider;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.lang.reflect.Constructor;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class NotifyingWorkflowExecutionRepositoryTest {

    private static final Instant NOW = Instant.parse("2026-12-08T00:00:00Z");

    private final List<WorkflowTerminalNotificationMapper<?>> mappers = List.of(
            new CreateSellableProductNotificationMapper(),
            new UpdateSellableProductNotificationMapper(),
            new UpdateProductVariantNotificationMapper()
    );

    @Test
    void save_createUpdateAndVariantTerminalStates_publishesTerminalEvents() {
        List<Object> published = new ArrayList<>();
        NotifyingWorkflowExecutionRepository repository = repositoryWith(published, mappers);

        CreateSellableProductInput createPayload = createInput("user-1");
        NodeExecution createNode = succeededNode("create-product-set");
        WorkflowStoredExecution createExec = execution(
                "wf-create",
                CreateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.COMPLETED,
                createPayload,
                Map.of("create-product-set", createNode),
                Map.of(),
                null
        );
        repository.save(createExec);

        UpdateSellableProductInput updatePayload = updateInput("user-2");
        NodeExecution updateNode = succeededNode("update-product");
        WorkflowStoredExecution updateExec = execution(
                "wf-update",
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.COMPLETED,
                updatePayload,
                Map.of("update-product", updateNode),
                Map.of(),
                null
        );
        repository.save(updateExec);

        UpdateProductVariantInput variantPayload = variantInput("user-3");
        NodeExecution variantNode = succeededNode("update-variant");
        NodeExecution priceFailedNode = failedNode("upsert-variant-price");
        WorkflowStoredExecution variantExec = execution(
                "wf-variant",
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.NEEDS_ATTENTION,
                variantPayload,
                Map.of(
                        "update-variant", variantNode,
                        "upsert-variant-price", priceFailedNode
                ),
                Map.of(),
                "pricing failed"
        );
        repository.save(variantExec);

        WorkflowTerminalTransitionEvent expectedCreate = new WorkflowTerminalTransitionEvent(
                "wf-create",
                CreateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.COMPLETED,
                "user-1",
                "merchant-1",
                "idem-wf-create",
                null,
                false
        );
        WorkflowTerminalTransitionEvent expectedUpdate = new WorkflowTerminalTransitionEvent(
                "wf-update",
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.COMPLETED,
                "user-2",
                "merchant-1",
                "idem-wf-update",
                null,
                false
        );
        WorkflowTerminalTransitionEvent expectedVariant = new WorkflowTerminalTransitionEvent(
                "wf-variant",
                UpdateProductVariantStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.NEEDS_ATTENTION,
                "user-3",
                "merchant-1",
                "idem-wf-variant",
                "pricing failed",
                true
        );

        assertThat(published).containsExactly(expectedCreate, expectedUpdate, expectedVariant);
    }

    @Test
    void save_uncompensatedAndCompensatedNodes_computesPartiallyApplied() {
        List<Object> published = new ArrayList<>();
        NotifyingWorkflowExecutionRepository repository = repositoryWith(published, mappers);

        UpdateSellableProductInput earlyFailInput = updateInput("user-1");
        NodeExecution earlyFailNode = failedNode("update-product");
        WorkflowStoredExecution earlyFailExec = execution(
                "wf-early-fail",
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.FAILED,
                earlyFailInput,
                Map.of("update-product", earlyFailNode),
                Map.of(),
                "catalog failed"
        );
        repository.save(earlyFailExec);

        UpdateSellableProductInput midFailInput = updateInput("user-1");
        NodeExecution midSucceeded = succeededNode("update-product");
        NodeExecution midFailed = failedNode("upsert-pricing");
        WorkflowStoredExecution midFailExec = execution(
                "wf-mid-fail",
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.FAILED,
                midFailInput,
                Map.of(
                        "update-product", midSucceeded,
                        "upsert-pricing", midFailed
                ),
                Map.of(),
                "pricing failed"
        );
        repository.save(midFailExec);

        CreateSellableProductInput compensatedInput = createInput("user-1");
        NodeExecution createdNode = succeededNode("create-product-set");
        NodeExecution pricingFailed = failedNode("create-pricing");
        NodeExecution compSucceeded = compensatedNode("comp:create-product-set");
        WorkflowStoredExecution compensatedExec = execution(
                "wf-compensated",
                CreateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.COMPENSATED,
                compensatedInput,
                Map.of(
                        "create-product-set", createdNode,
                        "create-pricing", pricingFailed
                ),
                Map.of("comp:create-product-set", compSucceeded),
                "pricing failed"
        );
        repository.save(compensatedExec);

        assertThat(published)
                .extracting(NotifyingWorkflowExecutionRepositoryTest::extractPartiallyApplied)
                .containsExactly(false, true, false);
    }

    @Test
    void createAndSave_nonTerminalBlankActorOrUnregistered_skipsNotification() {
        List<Object> published = new ArrayList<>();
        NotifyingWorkflowExecutionRepository repository = repositoryWith(published, mappers);

        UpdateSellableProductInput runningInput = updateInput("user-1");
        WorkflowStoredExecution runningExec = execution(
                "wf-running",
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.RUNNING,
                runningInput,
                Map.of(),
                Map.of(),
                null
        );
        repository.create(runningExec);

        UpdateSellableProductInput blankActorInput = updateInput("  ");
        WorkflowStoredExecution blankActorExec = execution(
                "wf-blank-actor",
                UpdateSellableProductStepDescriptors.WORKFLOW_NAME,
                ExecutionStatus.COMPLETED,
                blankActorInput,
                Map.of(),
                Map.of(),
                null
        );
        repository.save(blankActorExec);

        UpdateSellableProductInput unknownWorkflowInput = updateInput("user-1");
        WorkflowStoredExecution unknownExec = execution(
                "wf-unknown",
                "unregistered-workflow",
                ExecutionStatus.COMPLETED,
                unknownWorkflowInput,
                Map.of(),
                Map.of(),
                null
        );
        repository.save(unknownExec);

        assertThat(published).isEmpty();
    }

    @Test
    void constructor_duplicateWorkflowNameMappers_throwsIllegalState() {
        WorkflowExecutionRepository delegate = mock(WorkflowExecutionRepository.class);
        ApplicationEventPublisher publisher = mock(ApplicationEventPublisher.class);
        List<WorkflowTerminalNotificationMapper<?>> duplicateMappers = List.of(
                new UpdateSellableProductNotificationMapper(),
                new UpdateSellableProductNotificationMapper()
        );

        assertThatThrownBy(() -> new NotifyingWorkflowExecutionRepository(
                delegate,
                publisher,
                duplicateMappers
        )).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining(UpdateSellableProductStepDescriptors.WORKFLOW_NAME);
    }

    @Test
    void workflowDefinitions_allProviders_haveTerminalNotificationMappers() throws Exception {
        ClassFileImporter importer = new ClassFileImporter()
                .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS);
        JavaClasses classes = importer.importPackages("com.grab.service.workflow.internal.definition");

        Set<String> definedWorkflows = new LinkedHashSet<>();
        for (JavaClass javaClass : classes) {
            if (!javaClass.isAssignableTo(WorkflowDefinitionProvider.class) || javaClass.isInterface()) {
                continue;
            }
            Class<?> reflected = javaClass.reflect();
            Constructor<?> constructor = reflected.getDeclaredConstructor();
            WorkflowDefinitionProvider<?, ?> provider = (WorkflowDefinitionProvider<?, ?>) constructor.newInstance();
            Workflow identity = provider.identity();
            String workflowName = identity.name();
            definedWorkflows.add(workflowName);
        }

        Set<String> mappedWorkflows = mappers.stream()
                .map(WorkflowTerminalNotificationMapper::workflowName)
                .collect(Collectors.toSet());

        assertThat(mappedWorkflows).containsAll(definedWorkflows);
    }

    private static boolean extractPartiallyApplied(Object event) {
        WorkflowTerminalTransitionEvent transitionEvent = (WorkflowTerminalTransitionEvent) event;
        return transitionEvent.partiallyApplied();
    }

    private static NotifyingWorkflowExecutionRepository repositoryWith(
            List<Object> published,
            List<WorkflowTerminalNotificationMapper<?>> mappers
    ) {
        WorkflowExecutionRepository delegate = mock(WorkflowExecutionRepository.class);
        when(delegate.create(any())).thenAnswer(inv -> inv.getArgument(0));
        when(delegate.save(any())).thenAnswer(inv -> inv.getArgument(0));
        ApplicationEventPublisher publisher = published::add;
        return new NotifyingWorkflowExecutionRepository(delegate, publisher, mappers);
    }

    private static WorkflowStoredExecution execution(
            String executionId,
            String workflowName,
            ExecutionStatus status,
            Object input,
            Map<String, NodeExecution> nodes,
            Map<String, NodeExecution> compensationNodes,
            String failureReason
    ) {
        WorkflowExecutionState state = new WorkflowExecutionState(
                executionId,
                workflowName,
                1,
                "merchant-1",
                1,
                status,
                input,
                nodes,
                compensationNodes,
                Map.of(),
                Map.of(),
                Set.of(),
                failureReason,
                null
        );
        return new WorkflowStoredExecution(
                "merchant-1",
                1,
                "idem-" + executionId,
                state,
                NOW,
                NOW,
                1L
        );
    }

    private static NodeExecution succeededNode(String nodeId) {
        NodeExecution pending = NodeExecution.pending(nodeId);
        return pending.succeed("ok");
    }

    private static NodeExecution compensatedNode(String compensationNodeId) {
        NodeExecution pendingComp = NodeExecution.pendingCompensation(compensationNodeId, "undo");
        return pendingComp.succeed(null);
    }

    private static NodeExecution failedNode(String nodeId) {
        NodeAttempt initialAttempt = NodeAttempt.initial();
        return new NodeExecution(
                nodeId,
                NodeExecutionStatus.FAILED,
                WorkflowPhase.FORWARD,
                initialAttempt,
                null,
                null,
                "boom"
        );
    }

    private static CreateSellableProductInput createInput(String actorId) {
        CreateSellableProductInput.VariantInput variant =
                new CreateSellableProductInput.VariantInput("SKU-1", null, List.of(), true);
        CreateSellableProductInput.ProductInput product = new CreateSellableProductInput.ProductInput(
                "Tee",
                "cat-1",
                "NEW",
                null,
                "tee",
                "ACTIVE",
                List.of(variant)
        );
        return new CreateSellableProductInput(
                "merchant-1",
                actorId,
                product,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private static UpdateSellableProductInput updateInput(String actorId) {
        UpdateSellableProductInput.VariantSyncInput variantSync =
                new UpdateSellableProductInput.VariantSyncInput("LEAVE_AS_IS", List.of(), List.of());
        UpdateSellableProductInput.ProductInput product = new UpdateSellableProductInput.ProductInput(
                "Tee Updated",
                "cat-1",
                "NEW",
                null,
                "tee",
                "ACTIVE",
                variantSync
        );
        return new UpdateSellableProductInput(
                "merchant-1",
                actorId,
                "prod-1",
                null,
                product,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of()
        );
    }

    private static UpdateProductVariantInput variantInput(String actorId) {
        return new UpdateProductVariantInput(
                "merchant-1",
                actorId,
                "prod-1",
                "var-1",
                null,
                null,
                "SKU-1",
                null,
                true,
                null,
                List.of(),
                List.of(),
                List.of()
        );
    }
}
