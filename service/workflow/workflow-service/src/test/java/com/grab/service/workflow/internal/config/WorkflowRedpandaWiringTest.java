package com.grab.service.workflow.internal.config;

import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.outbox.infrastructure.adapter.out.spring.InProcessOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.ContractRoutingOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.OutboxContextRedpandaMessageHandler;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.outbox.redpanda.adapter.RedpandaOutboxEventDispatcher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import io.workflow.domain.core.status.WorkflowFailureClassification;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.core.status.WorkflowSignalOutcome;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class WorkflowRedpandaWiringTest {

    private final ApplicationContextRunner contextRunner = createContextRunner();

    @Test
    void wiresInProcessOutboxEventDispatcherWhenRedpandaDisabledOrOmitted() {
        contextRunner.run(context -> {
            OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
            assertThat(dispatcher).isInstanceOf(InProcessOutboxEventDispatcher.class);
            assertThat(context).doesNotHaveBean(RedpandaOutboxEventDispatcher.class);
        });

        contextRunner
                .withPropertyValues("redpanda.enabled=false")
                .run(context -> {
                    OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(dispatcher).isInstanceOf(InProcessOutboxEventDispatcher.class);
                    assertThat(context).doesNotHaveBean(RedpandaOutboxEventDispatcher.class);
                });
    }

    @Test
    void fallsBackToInProcessDispatcherWhenProducerDisabled() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.producer.enabled=false",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.consumer.group-id=grab.workflow.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(dispatcher).isInstanceOf(InProcessOutboxEventDispatcher.class);
                    assertThat(context).doesNotHaveBean(RedpandaOutboxEventDispatcher.class);
                });
    }

    @Test
    void wiresWorkflowTaskDispatchAndOutcomeContractsWithExecutionIdPartitionKey() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.consumer.group-id=grab.workflow.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(RedpandaOutboxEventDispatcher.class);
                    OutboxEventDispatcher primaryDispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(primaryDispatcher).isInstanceOf(ContractRoutingOutboxEventDispatcher.class);
                    RedpandaMessageHandler messageHandler = context.getBean(RedpandaMessageHandler.class);
                    assertThat(messageHandler).isInstanceOf(OutboxContextRedpandaMessageHandler.class);

                    RedpandaEventContractRegistry registry = context.getBean(RedpandaEventContractRegistry.class);

                    WorkflowTaskDispatchEvent dispatchEvent = new WorkflowTaskDispatchEvent(
                            "merchant-1",
                            "create-sellable-product",
                            1,
                            1,
                            "exec-123",
                            "create-product",
                            "catalog.create-product-set",
                            "op-1",
                            "att-1",
                            1,
                            WorkflowPhase.FORWARD,
                            "{\"payload\":\"ok\"}"
                    );
                    Optional<RedpandaEventContract<?>> dispatchContract = registry.findByEventClass(WorkflowTaskDispatchEvent.class);
                    assertThat(dispatchContract).isPresent();
                    assertThat(dispatchContract.get().eventType()).isEqualTo(WorkflowRedpandaEventContractsConfig.WORKFLOW_TASK_DISPATCHED);
                    assertThat(dispatchContract.get().extractPartitionKey(dispatchEvent)).isEqualTo("exec-123");

                    WorkflowTaskOutcomeEvent outcomeEvent = new WorkflowTaskOutcomeEvent(
                            "msg-1",
                            "exec-456",
                            "create-product.task",
                            "op-1",
                            "att-1",
                            1,
                            WorkflowPhase.FORWARD,
                            WorkflowSignalOutcome.SUCCEEDED,
                            "{}",
                            1,
                            "merchant-1",
                            WorkflowFailureClassification.UNCLASSIFIED,
                            null,
                            null,
                            Instant.parse("2026-12-05T00:00:00Z")
                    );
                    Optional<RedpandaEventContract<?>> outcomeContract = registry.findByEventClass(WorkflowTaskOutcomeEvent.class);
                    assertThat(outcomeContract).isPresent();
                    assertThat(outcomeContract.get().eventType()).isEqualTo(WorkflowRedpandaEventContractsConfig.WORKFLOW_TASK_OUTCOME);
                    assertThat(outcomeContract.get().extractPartitionKey(outcomeEvent)).isEqualTo("exec-456");
                });
    }

    private static ApplicationContextRunner createContextRunner() {
        return new ApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(
                        RedpandaAdapterConfiguration.class,
                        OutboxRedpandaAutoConfiguration.class
                ))
                .withUserConfiguration(
                        ServiceSharedConfiguration.class,
                        WorkflowRedpandaEventContractsConfig.class
                );
    }
}
