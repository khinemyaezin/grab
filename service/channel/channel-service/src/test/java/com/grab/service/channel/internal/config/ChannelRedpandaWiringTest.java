package com.grab.service.channel.internal.config;

import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.outbox.infrastructure.adapter.out.spring.InProcessOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.ContractRoutingOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.outbox.redpanda.adapter.RedpandaOutboxEventDispatcher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelEnabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelDisabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelEnabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskDispatchEvent;
import com.grab.workflow.infrastructure.event.WorkflowTaskOutcomeEvent;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

class ChannelRedpandaWiringTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    ServiceSharedConfiguration.class,
                    ChannelRedpandaEventContractsConfig.class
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
                    assertThat(registry.findByEventClass(SalesChannelSecurityManifestDeclaredIntegrationEvent.class))
                            .isPresent();
                    assertThat(registry.findByEventClass(SalesChannelCreatedIntegrationEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.SALES_CHANNEL_CREATED);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                    assertThat(registry.findByEventClass(MerchantWebsiteChannelCreatedIntegrationEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.MERCHANT_WEBSITE_CHANNEL_CREATED);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                    assertThat(registry.findByEventClass(SalesChannelEnabledIntegrationEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.SALES_CHANNEL_ENABLED);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                    assertThat(registry.findByEventClass(MerchantWebsiteChannelEnabledIntegrationEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.MERCHANT_WEBSITE_CHANNEL_ENABLED);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                    assertThat(registry.findByEventClass(SalesChannelDisabledIntegrationEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.SALES_CHANNEL_DISABLED);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                    assertThat(registry.findByEventClass(MerchantApprovedIntegrationEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.MERCHANT_APPROVED);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                    assertThat(registry.findByEventClass(WorkflowTaskDispatchEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.WORKFLOW_TASK_DISPATCHED);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                    assertThat(registry.findByEventClass(WorkflowTaskOutcomeEvent.class))
                            .isPresent()
                            .get()
                            .satisfies(contract -> {
                                assertThat(contract.eventType())
                                        .isEqualTo(ChannelRedpandaEventContractsConfig.WORKFLOW_TASK_OUTCOME);
                                assertThat(contract.schemaVersion()).isEqualTo(1);
                            });
                });
    }
}
