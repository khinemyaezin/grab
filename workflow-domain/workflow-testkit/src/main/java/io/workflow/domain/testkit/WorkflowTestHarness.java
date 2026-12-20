package io.workflow.domain.testkit;

import io.workflow.domain.engine.api.WorkflowTransitionEngine;
import io.workflow.domain.engine.api.WorkflowTransitionEngineFactory;
import io.workflow.domain.runtime.registry.InMemoryWorkflowDefinitionRegistry;
import io.workflow.domain.runtime.security.ExactMatchScopeAuthorizer;
import io.workflow.domain.runtime.service.DefaultWorkflowRuntime;
import io.workflow.domain.runtime.service.WorkflowExecutionLoader;
import io.workflow.domain.runtime.service.WorkflowTransitionRecorder;

public final class WorkflowTestHarness {

    private final InMemoryWorkflowDefinitionRegistry registry;
    private final InMemoryWorkflowExecutionStore executionStore;
    private final InMemoryWorkflowReceiptStores receiptStores;
    private final InMemoryWorkflowInfrastructure infrastructure;
    private final WorkflowTransitionEngine engine;
    private final DefaultWorkflowRuntime runtime;

    public WorkflowTestHarness() {
        this.registry = new InMemoryWorkflowDefinitionRegistry();
        this.executionStore = new InMemoryWorkflowExecutionStore();
        this.receiptStores = new InMemoryWorkflowReceiptStores();
        this.infrastructure = new InMemoryWorkflowInfrastructure();
        this.engine = WorkflowTransitionEngineFactory.create();
        WorkflowTransitionRecorder recorder = new WorkflowTransitionRecorder(
                executionStore,
                infrastructure,
                infrastructure
        );
        WorkflowExecutionLoader loader = new WorkflowExecutionLoader(
                registry,
                executionStore,
                executionStore,
                ExactMatchScopeAuthorizer.INSTANCE
        );
        this.runtime = new DefaultWorkflowRuntime(
                registry,
                registry,
                engine,
                executionStore,
                receiptStores,
                receiptStores,
                loader,
                recorder
        );
    }

    public InMemoryWorkflowDefinitionRegistry registry() {
        return registry;
    }

    public InMemoryWorkflowExecutionStore executionStore() {
        return executionStore;
    }

    public InMemoryWorkflowInfrastructure infrastructure() {
        return infrastructure;
    }

    public DefaultWorkflowRuntime runtime() {
        return runtime;
    }
}
