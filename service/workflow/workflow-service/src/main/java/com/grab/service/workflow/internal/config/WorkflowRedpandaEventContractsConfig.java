package com.grab.service.workflow.internal.config;

import com.grab.framework.workflow.WorkflowTaskDispatchEvent;
import com.grab.framework.workflow.WorkflowTaskOutcomeEvent;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class WorkflowRedpandaEventContractsConfig {

    public static final String WORKFLOW_TASK_DISPATCHED = "workflow.task.dispatched";
    public static final String WORKFLOW_TASK_OUTCOME = "workflow.task.outcome";
    private static final int SCHEMA_VERSION_V1 = 1;

    @Bean
    public RedpandaEventContractContributor workflowRedpandaEventContractContributor() {
        RedpandaEventContract<WorkflowTaskDispatchEvent> taskDispatched =
                RedpandaEventContract.of(
                        WORKFLOW_TASK_DISPATCHED,
                        SCHEMA_VERSION_V1,
                        WorkflowTaskDispatchEvent.class,
                        WorkflowTaskDispatchEvent::executionId
                );
        RedpandaEventContract<WorkflowTaskOutcomeEvent> taskOutcome =
                RedpandaEventContract.of(
                        WORKFLOW_TASK_OUTCOME,
                        SCHEMA_VERSION_V1,
                        WorkflowTaskOutcomeEvent.class,
                        WorkflowTaskOutcomeEvent::executionId
                );
        List<RedpandaEventContract<?>> contracts = List.of(taskDispatched, taskOutcome);
        return () -> contracts;
    }
}
