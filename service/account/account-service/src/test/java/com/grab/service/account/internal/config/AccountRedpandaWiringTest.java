package com.grab.service.account.internal.config;

import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.SerializedEvent;
import com.grab.framework.security.SecurityManifest;
import com.grab.framework.security.SecurityManifestDeclaredIntegrationEvent;
import com.grab.outbox.infrastructure.adapter.out.spring.InProcessOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.ContractRoutingOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.OutboxContextRedpandaMessageHandler;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.outbox.redpanda.adapter.RedpandaOutboxEventDispatcher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.consumer.RedpandaMessageHandler;
import com.grab.redpanda.adapter.message.RedpandaHeaders;
import com.grab.redpanda.adapter.message.RedpandaInboundMessage;
import com.grab.service.contract.event.account.identity.IdentitySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class AccountRedpandaWiringTest {

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    ServiceSharedConfiguration.class,
                    AccountRedpandaEventContractsConfig.class
            )
            .withConfiguration(AutoConfigurations.of(
                    OutboxRedpandaAutoConfiguration.class,
                    RedpandaAdapterConfiguration.class
            ));

    @Test
    void wiresInProcessOutboxEventDispatcherWhenRedpandaDisabled() {
        contextRunner
                .withPropertyValues("redpanda.enabled=false")
                .run(context -> {
                    assertThat(context.getBean(OutboxEventDispatcher.class))
                            .isInstanceOf(InProcessOutboxEventDispatcher.class);
                    assertThat(context).doesNotHaveBean(RedpandaOutboxEventDispatcher.class);
                });
    }

    @Test
    void wiresRedpandaOutboxEventDispatcherAndAllManifestContractsWhenEnabled() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.consumer.group-id=grab.account.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    assertThat(context).hasSingleBean(RedpandaOutboxEventDispatcher.class);
                    assertThat(context.getBean(OutboxEventDispatcher.class))
                            .isInstanceOf(ContractRoutingOutboxEventDispatcher.class);
                    assertThat(context.getBean(RedpandaMessageHandler.class))
                            .isInstanceOf(OutboxContextRedpandaMessageHandler.class);

                    RedpandaEventContractRegistry registry = context.getBean(RedpandaEventContractRegistry.class);
                    assertThat(registry.findByEventClass(IdentitySecurityManifestDeclaredIntegrationEvent.class)).isPresent();
                    assertThat(registry.findByEventClass(MerchantSecurityManifestDeclaredIntegrationEvent.class)).isPresent();
                    assertThat(registry.findByEventClass(CatalogSecurityManifestDeclaredIntegrationEvent.class)).isPresent();
                    assertThat(registry.findByEventClass(InventorySecurityManifestDeclaredIntegrationEvent.class)).isPresent();
                    assertThat(registry.findByEventClass(SalesChannelSecurityManifestDeclaredIntegrationEvent.class)).isPresent();

                    assertThat(registry.findByWireType(
                            AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED, 1)).isPresent();
                    assertThat(registry.findByWireType(
                            AccountRedpandaEventContractsConfig.SALES_CHANNEL_SECURITY_MANIFEST_DECLARED, 1)).isPresent();
                });
    }

    @Test
    void deserializesIncomingCatalogSecurityManifestIntoApplicationEventBusWithOutboxContext() {
        new ApplicationContextRunner()
                .withUserConfiguration(AccountRedpandaEventContractsConfig.class, CaptureListener.class)
                .withConfiguration(AutoConfigurations.of(
                        OutboxRedpandaAutoConfiguration.class,
                        RedpandaAdapterConfiguration.class
                ))
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.consumer.group-id=grab.account.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    SecurityManifest manifest = new SecurityManifest(
                            "catalog",
                            1,
                            List.of(),
                            List.of()
                    );
                    CatalogSecurityManifestDeclaredIntegrationEvent event =
                            new CatalogSecurityManifestDeclaredIntegrationEvent(
                                    manifest,
                                    "evt-cat-1",
                                    manifest.contentDigest(),
                                    Instant.parse("2026-12-03T10:00:00Z")
                            );
                    JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
                    SerializedEvent serialized = serializer.serialize(event);
                    UUID outboxEventId = UUID.randomUUID();
                    RedpandaInboundMessage inbound = new RedpandaInboundMessage(
                            outboxEventId,
                            AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED,
                            1,
                            "catalog",
                            Instant.parse("2026-12-03T10:00:00Z"),
                            "trace-cat-1",
                            RedpandaHeaders.JSON_CONTENT_TYPE,
                            Map.of(),
                            serialized.payload().getBytes(StandardCharsets.UTF_8),
                            serialized.payload(),
                            "grab.events.v1",
                            0,
                            1L
                    );

                    RedpandaMessageHandler handler = context.getBean(RedpandaMessageHandler.class);
                    handler.handle(inbound);

                    CaptureListener captureListener = context.getBean(CaptureListener.class);
                    assertThat(captureListener.received().get())
                            .isInstanceOf(CatalogSecurityManifestDeclaredIntegrationEvent.class);
                    assertThat(captureListener.received().get().moduleKey()).isEqualTo("catalog");
                    assertThat(captureListener.received().get().securityRevision()).isEqualTo(1);
                    assertThat(captureListener.receivedEventId().get()).isEqualTo(outboxEventId);
                });
    }

    @Component
    static class CaptureListener {

        private final AtomicReference<SecurityManifestDeclaredIntegrationEvent> received = new AtomicReference<>();
        private final AtomicReference<UUID> receivedEventId = new AtomicReference<>();

        @EventListener
        void onSecurityManifestDeclared(SecurityManifestDeclaredIntegrationEvent event) {
            received.set(event);
            receivedEventId.set(OutboxDeliveryContext.currentEventId().orElse(null));
        }

        AtomicReference<SecurityManifestDeclaredIntegrationEvent> received() {
            return received;
        }

        AtomicReference<UUID> receivedEventId() {
            return receivedEventId;
        }
    }
}
