package com.grab.service.account.internal.config;

import com.grab.framework.domain.Event;
import com.grab.framework.logger.slf4j.TraceContext;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.OutboxEventHeaders;
import com.grab.framework.outbox.SerializedEvent;
import com.grab.security.core.SecurityManifest;
import com.grab.security.core.role.RoleDeclaration;
import com.grab.outbox.infrastructure.adapter.out.spring.InProcessOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.ContractRoutingOutboxEventDispatcher;
import com.grab.outbox.redpanda.adapter.OutboxContextRedpandaMessageHandler;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.outbox.redpanda.adapter.RedpandaEventContract;
import com.grab.outbox.redpanda.adapter.RedpandaEventContractRegistry;
import com.grab.outbox.redpanda.adapter.RedpandaOutboxEventDispatcher;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.service.contract.event.account.identity.IdentitySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.identity.UserRegisteredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.C2cSellerApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantReactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantRoleDeclarationDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontActivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontCreatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontDeactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontStatusChangedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelEnabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.kafka.core.ConsumerFactory;
import org.springframework.kafka.listener.ConcurrentMessageListenerContainer;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AccountRedpandaWiringTest {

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
    void wiresAllFiveManifestContractsWithPartitionKeysAndExcludesLocalEvents() {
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
                    OutboxEventDispatcher primaryDispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(primaryDispatcher).isInstanceOf(ContractRoutingOutboxEventDispatcher.class);
                    BrokerMessageHandler messageHandler = context.getBean(BrokerMessageHandler.class);
                    assertThat(messageHandler).isInstanceOf(OutboxContextRedpandaMessageHandler.class);

                    RedpandaEventContractRegistry registry = context.getBean(RedpandaEventContractRegistry.class);

                    verifyManifestContract(
                            registry,
                            IdentitySecurityManifestDeclaredIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.IDENTITY_SECURITY_MANIFEST_DECLARED,
                            new IdentitySecurityManifestDeclaredIntegrationEvent(manifest("identity"), "evt-id"),
                            "identity"
                    );
                    verifyManifestContract(
                            registry,
                            MerchantSecurityManifestDeclaredIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.MERCHANT_SECURITY_MANIFEST_DECLARED,
                            new MerchantSecurityManifestDeclaredIntegrationEvent(manifest("merchant"), "evt-mer"),
                            "merchant"
                    );
                    verifyManifestContract(
                            registry,
                            CatalogSecurityManifestDeclaredIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED,
                            new CatalogSecurityManifestDeclaredIntegrationEvent(manifest("catalog"), "evt-cat"),
                            "catalog"
                    );
                    verifyManifestContract(
                            registry,
                            InventorySecurityManifestDeclaredIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.INVENTORY_SECURITY_MANIFEST_DECLARED,
                            new InventorySecurityManifestDeclaredIntegrationEvent(manifest("inventory"), "evt-inv"),
                            "inventory"
                    );
                    verifyManifestContract(
                            registry,
                            LocationDisplayChangedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.INVENTORY_LOCATION_DISPLAY_CHANGED,
                            new LocationDisplayChangedIntegrationEvent(
                                    "loc-1",
                                    "Main Warehouse",
                                    "WH-01",
                                    Instant.parse("2026-12-03T10:00:00Z"),
                                    1
                            ),
                            "loc-1"
                    );
                    verifyManifestContract(
                            registry,
                            SalesChannelSecurityManifestDeclaredIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.SALES_CHANNEL_SECURITY_MANIFEST_DECLARED,
                            new SalesChannelSecurityManifestDeclaredIntegrationEvent(manifest("saleschannel"), "evt-sc"),
                            "saleschannel"
                    );

                    Instant now = Instant.parse("2026-12-21T00:00:00Z");
                    verifyManifestContract(
                            registry,
                            MerchantApprovedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.MERCHANT_APPROVED,
                            new MerchantApprovedIntegrationEvent(
                                    "mer-1", "THIRD_PARTY", "SG", now, 1
                            ),
                            "mer-1"
                    );
                    verifyManifestContract(
                            registry,
                            C2cSellerApprovedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.C2C_SELLER_APPROVED,
                            new C2cSellerApprovedIntegrationEvent(
                                    "mer-2", "12 Main", null, "Yangon", "YG", "11111", "MM", now, 1
                            ),
                            "mer-2"
                    );
                    verifyManifestContract(
                            registry,
                            MerchantReactivatedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.MERCHANT_REACTIVATED,
                            new MerchantReactivatedIntegrationEvent(
                                    "mer-1", "user-1", "Urban Wear", "THIRD_PARTY", "ACTIVE", now, 1),
                            "mer-1"
                    );
                    verifyManifestContract(
                            registry,
                            StorefrontCreatedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.STOREFRONT_CREATED,
                            new StorefrontCreatedIntegrationEvent(
                                    "sf-1", "mer-1", "Urban Wear", "urban-wear", "ACTIVE", now, 1),
                            "sf-1"
                    );
                    verifyManifestContract(
                            registry,
                            StorefrontActivatedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.STOREFRONT_ACTIVATED,
                            new StorefrontActivatedIntegrationEvent(
                                    "sf-1", "mer-1", now, 1),
                            "sf-1"
                    );
                    verifyManifestContract(
                            registry,
                            StorefrontStatusChangedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.STOREFRONT_STATUS_CHANGED,
                            new StorefrontStatusChangedIntegrationEvent(
                                    "sf-1", "mer-1", "urban-wear", "DRAFT", "ACTIVE", now, 1),
                            "sf-1"
                    );
                    verifyManifestContract(
                            registry,
                            StorefrontDeactivatedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.STOREFRONT_DEACTIVATED,
                            new StorefrontDeactivatedIntegrationEvent(
                                    "sf-1", "mer-1", now, 1),
                            "sf-1"
                    );
                    verifyManifestContract(
                            registry,
                            MerchantWebsiteChannelCreatedIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.MERCHANT_WEBSITE_CHANNEL_CREATED,
                            new MerchantWebsiteChannelCreatedIntegrationEvent(
                                    "ch-1", "mer-1", now, 1),
                            "mer-1"
                    );
                    verifyManifestContract(
                            registry,
                            MerchantWebsiteChannelEnabledIntegrationEvent.class,
                            AccountRedpandaEventContractsConfig.MERCHANT_WEBSITE_CHANNEL_ENABLED,
                            new MerchantWebsiteChannelEnabledIntegrationEvent("ch-1", "mer-1", now, 1),
                            "mer-1"
                    );

                    Optional<RedpandaEventContract<?>> roleDeclarationContract =
                            registry.findByEventClass(MerchantRoleDeclarationDeclaredIntegrationEvent.class);
                    Optional<RedpandaEventContract<?>> userRegisteredContract =
                            registry.findByEventClass(UserRegisteredIntegrationEvent.class);

                    assertThat(roleDeclarationContract).isEmpty();
                    assertThat(userRegisteredContract).isEmpty();
                });
    }

    @Test
    void wiresConsumerDisabledAndProducerDisabledModesCleanly() {
        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.consumer.enabled=false"
                )
                .run(context -> {
                    OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(dispatcher).isInstanceOf(ContractRoutingOutboxEventDispatcher.class);
                    assertThat(context).hasSingleBean(MessageBrokerPublisher.class);
                    assertThat(context).doesNotHaveBean(BrokerMessageHandler.class);
                    assertThat(context).doesNotHaveBean(ConsumerFactory.class);
                    assertThat(context).doesNotHaveBean(ConcurrentMessageListenerContainer.class);
                });

        contextRunner
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.producer.enabled=false",
                        "redpanda.consumer.group-id=grab.account.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(dispatcher).isInstanceOf(InProcessOutboxEventDispatcher.class);
                    assertThat(context).doesNotHaveBean(MessageBrokerPublisher.class);
                    assertThat(context).doesNotHaveBean(RedpandaOutboxEventDispatcher.class);
                    assertThat(context).hasSingleBean(BrokerMessageHandler.class);
                    assertThat(context).hasSingleBean(ConcurrentMessageListenerContainer.class);
                });
    }

    @Test
    void routesRegisteredEventsToRedpandaWithTraceAndUnregisteredEventsInProcess() {
        MessageBrokerPublisher mockPublisher = Mockito.mock(MessageBrokerPublisher.class);
        AccountRedpandaEventObserver mockObserver = Mockito.mock(AccountRedpandaEventObserver.class);

        contextRunner
                .withUserConfiguration(AccountRedpandaEventSink.class)
                .withBean(MessageBrokerPublisher.class, () -> mockPublisher)
                .withBean(AccountRedpandaEventObserver.class, () -> mockObserver)
                .withPropertyValues(
                        "redpanda.enabled=true",
                        "redpanda.topic=grab.events.v1",
                        "spring.kafka.bootstrap-servers=localhost:19092",
                        "redpanda.consumer.group-id=grab.account.events.v1",
                        "redpanda.consumer.auto-startup=false"
                )
                .run(context -> {
                    OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
                    assertThat(dispatcher).isInstanceOf(ContractRoutingOutboxEventDispatcher.class);

                    SecurityManifest catalogManifest = manifest("catalog");
                    CatalogSecurityManifestDeclaredIntegrationEvent manifestEvent =
                            new CatalogSecurityManifestDeclaredIntegrationEvent(catalogManifest, "evt-cat-1");
                    UUID manifestEventId = UUID.randomUUID();
                    dispatchWithOutboxContext(dispatcher, manifestEvent, manifestEventId, "trace-out-1");

                    ArgumentCaptor<BrokerOutboundMessage> outboundCaptor =
                            ArgumentCaptor.forClass(BrokerOutboundMessage.class);
                    verify(mockPublisher).publish(outboundCaptor.capture());
                    BrokerOutboundMessage outbound = outboundCaptor.getValue();
                    String outboundEventType = outbound.eventType();
                    int outboundVersion = outbound.schemaVersion();
                    String outboundPartitionKey = outbound.partitionKey();
                    String outboundTraceId = outbound.traceId();
                    UUID outboundMessageId = outbound.messageId();

                    assertThat(outboundEventType)
                            .isEqualTo(AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED);
                    assertThat(outboundVersion).isEqualTo(1);
                    assertThat(outboundPartitionKey).isEqualTo("catalog");
                    assertThat(outboundTraceId).isEqualTo("trace-out-1");
                    assertThat(outboundMessageId).isEqualTo(manifestEventId);
                    verifyNoInteractions(mockObserver);

                    RoleDeclaration roleDeclaration = new RoleDeclaration(
                            "merchant", "MERCHANT_ADMIN", "merchant.account", 1, Map.of("merchant", 1), List.of());
                    MerchantRoleDeclarationDeclaredIntegrationEvent localRoleEvent =
                            new MerchantRoleDeclarationDeclaredIntegrationEvent(roleDeclaration, "evt-role-1");
                    UUID localRoleEventId = UUID.randomUUID();
                    dispatchWithOutboxContext(dispatcher, localRoleEvent, localRoleEventId, "trace-local-1");

                    verify(mockObserver).onRoleDeclarationReceived(localRoleEvent, localRoleEventId);
                    verify(mockPublisher).publish(outbound);
                });
    }

    @Test
    void deserializesIncomingCatalogSecurityManifestIntoApplicationEventBusWithOutboxAndTraceContext() {
        AccountRedpandaEventObserver mockObserver = Mockito.mock(AccountRedpandaEventObserver.class);
        ApplicationEventPublisher unusedPublisher = Mockito.mock(ApplicationEventPublisher.class);
        assertThat(unusedPublisher).isNotNull();

        new ApplicationContextRunner()
                .withUserConfiguration(AccountRedpandaEventContractsConfig.class, AccountRedpandaEventSink.class)
                .withBean(AccountRedpandaEventObserver.class, () -> mockObserver)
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
                    SecurityManifest manifest = manifest("catalog");
                    String digest = manifest.contentDigest();
                    Instant publishedAt = Instant.parse("2026-12-03T10:00:00Z");
                    CatalogSecurityManifestDeclaredIntegrationEvent event =
                            new CatalogSecurityManifestDeclaredIntegrationEvent(
                                    manifest, "evt-cat-1", digest, publishedAt);
                    JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
                    SerializedEvent serialized = serializer.serialize(event);
                    String payload = serialized.payload();
                    byte[] rawPayload = payload.getBytes(StandardCharsets.UTF_8);
                    UUID outboxEventId = UUID.randomUUID();

                    BrokerInboundMessage inbound = new BrokerInboundMessage(
                            outboxEventId,
                            AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED,
                            1,
                            "catalog",
                            publishedAt,
                            "trace-cat-1",
                            BrokerHeaders.JSON_CONTENT_TYPE,
                            Map.of(),
                            rawPayload,
                            payload,
                            "grab.events.v1",
                            0,
                            1L
                    );

                    BrokerMessageHandler handler = context.getBean(BrokerMessageHandler.class);
                    handler.handle(inbound);

                    ArgumentCaptor<CatalogSecurityManifestDeclaredIntegrationEvent> eventCaptor =
                            ArgumentCaptor.forClass(CatalogSecurityManifestDeclaredIntegrationEvent.class);
                    ArgumentCaptor<UUID> eventIdCaptor = ArgumentCaptor.forClass(UUID.class);
                    ArgumentCaptor<String> traceIdCaptor = ArgumentCaptor.forClass(String.class);
                    verify(mockObserver).onManifestReceived(
                            eventCaptor.capture(), eventIdCaptor.capture(), traceIdCaptor.capture());

                    CatalogSecurityManifestDeclaredIntegrationEvent captured = eventCaptor.getValue();
                    String moduleKey = captured.moduleKey();
                    int securityRevision = captured.securityRevision();
                    UUID capturedEventId = eventIdCaptor.getValue();
                    String capturedTraceId = traceIdCaptor.getValue();

                    assertThat(moduleKey).isEqualTo("catalog");
                    assertThat(securityRevision).isEqualTo(1);
                    assertThat(capturedEventId).isEqualTo(outboxEventId);
                    assertThat(capturedTraceId).isEqualTo("trace-cat-1");
                    assertThat(TraceContext.current()).isNull();
                });
    }

    private static ApplicationContextRunner createContextRunner() {
        AutoConfigurations autoConfigurations = AutoConfigurations.of(
                OutboxRedpandaAutoConfiguration.class,
                RedpandaAdapterConfiguration.class
        );
        return new ApplicationContextRunner()
                .withUserConfiguration(
                        ServiceSharedConfiguration.class,
                        AccountRedpandaEventContractsConfig.class
                )
                .withConfiguration(autoConfigurations);
    }

    private static SecurityManifest manifest(String moduleKey) {
        return new SecurityManifest(moduleKey, 1, List.of(), List.of());
    }

    private static <T extends Event> void verifyManifestContract(
            RedpandaEventContractRegistry registry,
            Class<T> eventClass,
            String expectedWireType,
            T sampleEvent,
            String expectedPartitionKey
    ) {
        Optional<RedpandaEventContract<?>> byClass = registry.findByEventClass(eventClass);
        Optional<RedpandaEventContract<?>> byWireType = registry.findByWireType(expectedWireType, 1);
        Optional<RedpandaEventContract<?>> unsupportedVersion = registry.findByWireType(expectedWireType, 2);

        assertThat(byClass).isPresent();
        assertThat(byWireType).isPresent();
        assertThat(unsupportedVersion).isEmpty();

        RedpandaEventContract<?> contract = byClass.get();
        String wireType = contract.eventType();
        int schemaVersion = contract.schemaVersion();
        String partitionKey = contract.extractPartitionKey(sampleEvent);

        assertThat(wireType).isEqualTo(expectedWireType);
        assertThat(schemaVersion).isEqualTo(1);
        assertThat(partitionKey).isEqualTo(expectedPartitionKey);
    }

    private static void dispatchWithOutboxContext(
            OutboxEventDispatcher dispatcher,
            Event event,
            UUID eventId,
            String traceId
    ) {
        JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
        SerializedEvent serialized = serializer.serialize(event);
        Instant occurredAt = Instant.parse("2026-12-03T12:00:00Z");
        String eventType = serialized.eventType();
        int eventVersion = serialized.eventVersion();
        String payload = serialized.payload();
        String baseHeaders = serialized.headers();
        String headersWithTrace = OutboxEventHeaders.mergeTraceId(baseHeaders, traceId);
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                eventType,
                "SecurityManifest",
                null,
                eventVersion,
                occurredAt,
                payload,
                headersWithTrace
        );
        OutboxDeliveryContext.run(metadata, () -> dispatcher.dispatch(event));
    }
}
