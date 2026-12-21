package com.grab.service.account.internal.config;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.SerializedEvent;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.framework.messaging.consumer.BrokerMessageHandler;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.framework.messaging.message.BrokerInboundMessage;
import com.grab.framework.messaging.message.BrokerOutboundMessage;
import com.grab.framework.messaging.publisher.MessageBrokerPublisher;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.service.account.identity.internal.adapter.inbound.event.InventoryScopeDisplayProjectionListener;
import com.grab.service.account.identity.internal.adapter.inbound.event.MerchantScopeDisplayProjectionListener;
import com.grab.service.account.identity.internal.command.handler.UpdateScopeDisplayCommandHandler;
import com.grab.service.account.merchant.internal.adapter.outbound.event.MerchantLifecycleEventPublisher;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import com.identity.application.port.inbound.UpdateScopeDisplayUseCase;
import com.identity.application.port.outbound.ScopeDisplayViewRepository;
import com.identity.application.service.UpdateScopeDisplayService;
import com.grab.framework.id.impl.CommonId;
import com.merchant.domain.event.MerchantApplicationStartedEvent;
import com.merchant.domain.event.MerchantProfileUpdatedEvent;
import com.merchant.domain.event.StorefrontBrandingUpdatedEvent;
import com.merchant.domain.event.StorefrontCreatedEvent;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontName;
import com.merchant.domain.valueobject.StorefrontSlug;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ScopeDisplayProjectionFlowTest {

    private static final String TOPIC = "grab.events.v1";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    ServiceSharedConfiguration.class,
                    AccountBusConfig.class,
                    AccountRedpandaEventContractsConfig.class,
                    MerchantLifecycleEventPublisher.class,
                    MerchantScopeDisplayProjectionListener.class,
                    InventoryScopeDisplayProjectionListener.class,
                    UpdateScopeDisplayCommandHandler.class,
                    TestSupportConfig.class
            )
            .withConfiguration(AutoConfigurations.of(
                    OutboxRedpandaAutoConfiguration.class,
                    RedpandaAdapterConfiguration.class
            ))
            .withPropertyValues(
                    "redpanda.enabled=true",
                    "redpanda.topic=" + TOPIC,
                    "spring.kafka.bootstrap-servers=localhost:19092",
                    "redpanda.consumer.group-id=grab.account.events.v1",
                    "redpanda.consumer.auto-startup=false"
            );

    @Test
    void projectsMerchantAndStorefrontDomainEventsThroughOutboxWithRevisionGuardAndCompositeKeys() {
        contextRunner.run(context -> {
            ApplicationEventPublisher publisher = context;
            CapturingOutboxProducer merchantOutbox = context.getBean(CapturingOutboxProducer.class);
            CapturingBrokerPublisher brokerPublisher = context.getBean(CapturingBrokerPublisher.class);
            BrokerMessageHandler brokerHandler = context.getBean(BrokerMessageHandler.class);
            OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
            InMemoryScopeDisplayStore store = context.getBean(InMemoryScopeDisplayStore.class);
            Instant t1 = Instant.parse("2026-12-05T10:00:00Z");
            Instant t2 = Instant.parse("2026-12-05T10:05:00Z");

            publisher.publishEvent(new MerchantApplicationStartedEvent(
                    "shared-1", "Acme Draft", "user-1", "DRAFT", "user-1", 1L, t1
            ));
            publisher.publishEvent(new MerchantProfileUpdatedEvent(
                    "shared-1", "Acme Official", 2L, t2
            ));
            publisher.publishEvent(new StorefrontCreatedEvent(
                    "shared-1", "merchant-9", "Downtown", "downtown", "DRAFT", 1L, t1
            ));
            publisher.publishEvent(new StorefrontBrandingUpdatedEvent(
                    new CommonId("shared-1"),
                    new CommonId("merchant-9"),
                    new StorefrontName("Downtown"),
                    new StorefrontName("Downtown Flagship"),
                    new StorefrontSlug("downtown"),
                    new StorefrontSlug("downtown-flagship"),
                    StorefrontBranding.empty(),
                    List.of(),
                    2L,
                    t2
            ));

            List<Event> outboxed = merchantOutbox.drain();
            assertThat(outboxed).hasSize(4);

            UUID firstDeliveryId = UUID.randomUUID();
            dispatchOutboxEvent(dispatcher, outboxed.get(0), firstDeliveryId);
            dispatchOutboxEvent(dispatcher, outboxed.get(1), UUID.randomUUID());
            dispatchOutboxEvent(dispatcher, outboxed.get(2), UUID.randomUUID());
            List<BrokerOutboundMessage> brokerMessages = brokerPublisher.drain();
            assertThat(brokerMessages).hasSize(1);
            BrokerOutboundMessage storefrontOutbound = brokerMessages.getFirst();
            assertThat(storefrontOutbound.eventType())
                    .isEqualTo(AccountRedpandaEventContractsConfig.STOREFRONT_CREATED);
            deliverOutboundToInbound(brokerHandler, storefrontOutbound);
            dispatchOutboxEvent(dispatcher, outboxed.get(3), UUID.randomUUID());
            List<BrokerOutboundMessage> renameMessages = brokerPublisher.drain();
            assertThat(renameMessages).hasSize(1);
            BrokerOutboundMessage renameOutbound = renameMessages.getFirst();
            assertThat(renameOutbound.eventType())
                    .isEqualTo(AccountRedpandaEventContractsConfig.STOREFRONT_BRANDING_UPDATED);
            deliverOutboundToInbound(brokerHandler, renameOutbound);

            DisplaySnapshot merchantSnapshot = store.get("merchant.account", "shared-1");
            DisplaySnapshot storefrontSnapshot = store.get("merchant.storefront", "shared-1");

            assertThat(merchantSnapshot).isNotNull();
            assertThat(merchantSnapshot.title()).isEqualTo("Acme Official");
            assertThat(merchantSnapshot.subtitle()).isNull();
            assertThat(merchantSnapshot.sourceRevision()).isEqualTo(2L);

            assertThat(storefrontSnapshot).isNotNull();
            assertThat(storefrontSnapshot.title()).isEqualTo("Downtown Flagship");
            assertThat(storefrontSnapshot.subtitle()).isEqualTo("downtown-flagship");
            assertThat(storefrontSnapshot.sourceRevision()).isEqualTo(2L);

            dispatchOutboxEvent(dispatcher, outboxed.get(0), firstDeliveryId);
            assertThat(store.get("merchant.account", "shared-1").title()).isEqualTo("Acme Official");

            dispatchOutboxEvent(dispatcher, outboxed.get(0), UUID.randomUUID());
            assertThat(store.get("merchant.account", "shared-1").title()).isEqualTo("Acme Official");
            assertThat(store.get("merchant.account", "shared-1").sourceRevision()).isEqualTo(2L);
        });
    }

    @Test
    void projectsInventoryLocationDisplayFromRedpandaInboundMessage() {
        contextRunner.run(context -> {
            BrokerMessageHandler handler = context.getBean(BrokerMessageHandler.class);
            InMemoryScopeDisplayStore store = context.getBean(InMemoryScopeDisplayStore.class);
            Instant newerTime = Instant.parse("2026-12-05T12:00:00Z");
            Instant olderTime = Instant.parse("2026-12-05T11:00:00Z");

            LocationDisplayChangedIntegrationEvent newerEvent = new LocationDisplayChangedIntegrationEvent(
                    "loc-1", "Central Warehouse", "WH-CENTRAL", newerTime, 1
            );
            LocationDisplayChangedIntegrationEvent olderEvent = new LocationDisplayChangedIntegrationEvent(
                    "loc-1", "Old Warehouse", "WH-OLD", olderTime, 1
            );

            handleInboundLocationEvent(handler, newerEvent, UUID.randomUUID(), newerTime);
            handleInboundLocationEvent(handler, olderEvent, UUID.randomUUID(), olderTime);

            DisplaySnapshot snapshot = store.get("inventory.fulfillment-location", "loc-1");
            assertThat(snapshot).isNotNull();
            assertThat(snapshot.title()).isEqualTo("Central Warehouse");
            assertThat(snapshot.subtitle()).isEqualTo("WH-CENTRAL");
            assertThat(snapshot.sourceRevision()).isEqualTo(newerTime.toEpochMilli());
        });
    }

    private static void dispatchOutboxEvent(OutboxEventDispatcher dispatcher, Event event, UUID eventId) {
        JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
        SerializedEvent serialized = serializer.serialize(event);
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                serialized.eventType(),
                "ScopeDisplayTest",
                null,
                serialized.eventVersion(),
                Instant.now(),
                serialized.payload(),
                serialized.headers()
        );
        OutboxDeliveryContext.run(metadata, () -> dispatcher.dispatch(event));
    }

    private static void handleInboundLocationEvent(
            BrokerMessageHandler handler,
            LocationDisplayChangedIntegrationEvent event,
            UUID eventId,
            Instant occurredAt
    ) {
        JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
        SerializedEvent serialized = serializer.serialize(event);
        String payload = serialized.payload();
        byte[] rawPayload = payload.getBytes(StandardCharsets.UTF_8);
        BrokerInboundMessage message = new BrokerInboundMessage(
                eventId,
                AccountRedpandaEventContractsConfig.INVENTORY_LOCATION_DISPLAY_CHANGED,
                1,
                event.locationId(),
                occurredAt,
                "trace-inv-1",
                BrokerHeaders.JSON_CONTENT_TYPE,
                Map.of(),
                rawPayload,
                payload,
                TOPIC,
                0,
                1L
        );
        handler.handle(message);
    }

    private static void deliverOutboundToInbound(BrokerMessageHandler handler, BrokerOutboundMessage outbound) {
        String payload = outbound.payload();
        byte[] rawPayload = payload.getBytes(StandardCharsets.UTF_8);
        BrokerInboundMessage inbound = new BrokerInboundMessage(
                outbound.messageId(),
                outbound.eventType(),
                outbound.schemaVersion(),
                outbound.partitionKey(),
                outbound.occurredAt(),
                outbound.traceId(),
                outbound.contentType(),
                outbound.headers(),
                rawPayload,
                payload,
                TOPIC,
                0,
                1L
        );
        handler.handle(inbound);
    }

    static class CapturingBrokerPublisher implements MessageBrokerPublisher {
        private final List<BrokerOutboundMessage> messages = new ArrayList<>();

        @Override
        public void publish(BrokerOutboundMessage message) {
            messages.add(message);
        }

        @Override
        public void publish(String topic, BrokerOutboundMessage message) {
            messages.add(message);
        }

        List<BrokerOutboundMessage> drain() {
            List<BrokerOutboundMessage> copy = List.copyOf(messages);
            messages.clear();
            return copy;
        }
    }

    record DisplaySnapshot(String scopeKey, String scopeId, String title, String subtitle, Long sourceRevision) {
    }

    static class CapturingOutboxProducer implements DomainEventProducer {
        private final List<Event> events = new ArrayList<>();

        @Override
        public void produce(String aggregateType, String aggregateId, List<Event> pending) {
            if (pending != null) {
                events.addAll(pending);
            }
        }

        List<Event> drain() {
            List<Event> copy = List.copyOf(events);
            events.clear();
            return copy;
        }
    }

    static class InMemoryScopeDisplayStore implements ScopeDisplayViewRepository {
        private final Map<String, DisplaySnapshot> rows = new HashMap<>();

        @Override
        public void update(String scopeKey, Id scopeId, String title, String subtitle, Long sourceRevision) {
            String scopeIdValue = scopeId.getValue();
            String compositeKey = key(scopeKey, scopeIdValue);
            DisplaySnapshot existing = rows.get(compositeKey);
            if (existing != null
                    && existing.sourceRevision() != null
                    && sourceRevision != null
                    && sourceRevision < existing.sourceRevision()) {
                return;
            }
            Long revisionToStore = sourceRevision != null
                    ? sourceRevision
                    : existing == null ? null : existing.sourceRevision();
            DisplaySnapshot updated = new DisplaySnapshot(scopeKey, scopeIdValue, title, subtitle, revisionToStore);
            rows.put(compositeKey, updated);
        }

        DisplaySnapshot get(String scopeKey, String scopeId) {
            return rows.get(key(scopeKey, scopeId));
        }

        private static String key(String scopeKey, String scopeId) {
            return scopeKey + "::" + scopeId;
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class TestSupportConfig {

        @Bean("merchantDomainEventProducer")
        CapturingOutboxProducer merchantDomainEventProducer() {
            return new CapturingOutboxProducer();
        }

        @Bean
        CapturingBrokerPublisher capturingBrokerPublisher() {
            return new CapturingBrokerPublisher();
        }

        @Bean("identityTransactionManager")
        PlatformTransactionManager identityTransactionManager() {
            return new PlatformTransactionManager() {
                @Override
                public TransactionStatus getTransaction(TransactionDefinition definition) {
                    return new SimpleTransactionStatus();
                }

                @Override
                public void commit(TransactionStatus status) {
                }

                @Override
                public void rollback(TransactionStatus status) {
                }
            };
        }

        @Bean("identityProcessedEventRepository")
        ProcessedEventRepository identityProcessedEventRepository() {
            Set<String> seen = new HashSet<>();
            return new ProcessedEventRepository() {
                @Override
                public boolean markProcessed(String consumer, UUID eventId) {
                    String key = consumer + "::" + eventId;
                    return seen.add(key);
                }

                @Override
                public int deleteProcessedBefore(Instant cutoff, int limit) {
                    return 0;
                }
            };
        }

        @Bean
        InMemoryScopeDisplayStore scopeDisplayViewRepository() {
            return new InMemoryScopeDisplayStore();
        }

        @Bean
        UpdateScopeDisplayUseCase updateScopeDisplayUseCase(ScopeDisplayViewRepository displays) {
            return new UpdateScopeDisplayService(displays);
        }
    }
}
