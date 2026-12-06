package com.grab.service.workflow.internal.config;

import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractContributor;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class WorkflowRedpandaEventContractsConfig {

    public static final String WORKFLOW_TASK_DISPATCHED = "workflow.task.dispatched";
    public static final String WORKFLOW_TASK_OUTCOME = "workflow.task.outcome";
    public static final int SCHEMA_VERSION_V1 = 1;

    @Bean
    public RedpandaEventContractContributor workflowRedpandaEventContractContributor() {
        RedpandaEventContract<WorkflowTaskDispatchEvent> dispatchedContract = RedpandaEventContract.of(
                WORKFLOW_TASK_DISPATCHED,
                SCHEMA_VERSION_V1,
                WorkflowTaskDispatchEvent.class,
                WorkflowTaskDispatchEvent::executionId
        );
        RedpandaEventContract<WorkflowTaskOutcomeEvent> outcomeContract = RedpandaEventContract.of(
                WORKFLOW_TASK_OUTCOME,
                SCHEMA_VERSION_V1,
                WorkflowTaskOutcomeEvent.class,
                WorkflowTaskOutcomeEvent::executionId
        );
        List<RedpandaEventContract<?>> contracts = List.of(dispatchedContract, outcomeContract);
        return () -> contracts;
    }
}
