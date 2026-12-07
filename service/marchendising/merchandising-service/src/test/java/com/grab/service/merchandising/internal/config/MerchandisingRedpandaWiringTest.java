package com.grab.service.merchandising.internal.config;

import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.outbox.infrastructure.adapter.out.spring.InProcessOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.ContractRoutingOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.outbox.redpanda.adapter.RedpandaOutboxEventDispatcher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class MerchandisingRedpandaWiringTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    ServiceSharedConfiguration.class,
                    MerchandisingRedpandaEventContractsConfig.class
            )
            .withConfiguration(AutoConfigurations.of(
                    OutboxRedpandaAutoConfiguration.class,
                    RedpandaAdapterConfiguration.class
            ));

    @Test
    void wiresInProcessDispatcherWhenDisabledAndRedpandaDispatcherWhenEnabled() {
        contextRunner
                .withPropertyValues("redpanda.enabled=false")
                .run(context -> assertThat(context.getBean(OutboxEventDispatcher.class))
                        .isInstanceOf(InProcessOutboxEventDispatcher.class));

        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.consumer.enabled=false"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(RedpandaOutboxEventDispatcher.class);
                    assertThat(context.getBean(OutboxEventDispatcher.class))
                            .isInstanceOf(ContractRoutingOutboxEventDispatcher.class);

                    RedpandaEventContractRegistry registry = context.getBean(RedpandaEventContractRegistry.class);
                    assertThat(registry.findByEventClass(CatalogSecurityManifestDeclaredIntegrationEvent.class))
                            .isPresent();
                    assertThat(registry.findByEventClass(InventorySecurityManifestDeclaredIntegrationEvent.class))
                            .isPresent();
                    assertThat(registry.findByEventClass(LocationDisplayChangedIntegrationEvent.class))
                            .isPresent();
                    assertThat(registry.findByEventClass(WorkflowTaskDispatchEvent.class))
                            .isPresent();
                    assertThat(registry.findByEventClass(WorkflowTaskOutcomeEvent.class))
                            .isPresent();
                });
    }
}
