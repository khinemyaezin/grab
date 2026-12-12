package com.grab.service.account.internal.config;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.domain.Event;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.SerializedEvent;
import com.grab.framework.security.AuthorityDefinition;
import com.grab.framework.security.ScopeDeclaration;
import com.grab.framework.security.SecurityDependency;
import com.grab.framework.security.SecurityManifest;
import com.grab.framework.security.role.RoleDeclaration;
import com.grab.framework.security.role.RoleDeclarationDeclaredIntegrationEvent;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.framework.messaging.exception.UnsupportedBrokerMessageException;
import com.grab.framework.messaging.message.BrokerHeaders;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.consumer.InboundMessageReader;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerListener;
import com.grab.service.account.identity.internal.adapter.inbound.event.IdentitySecurityManifestRegistrationListener;
import com.grab.service.account.identity.internal.command.handler.RegisterSecurityManifestCommandHandler;
import com.grab.service.account.identity.internal.command.handler.RevalidateSecurityManifestCommandHandler;
import com.grab.service.contract.event.account.identity.IdentitySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantRoleDeclarationDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import com.identity.application.model.write.RegisterSecurityManifestResult;
import com.identity.application.model.write.RevalidateSecurityManifestCommand;
import com.identity.application.port.inbound.RevalidateSecurityManifestUseCase;
import com.identity.application.port.outbound.EventDeliveryIdPort;
import com.identity.application.service.RegisterSecurityManifestService;
import com.identity.application.service.RevalidateSecurityManifestService;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SecurityManifestInboxRepository;
import com.identity.domain.port.outbound.SecurityManifestRevisionRepository;
import com.identity.domain.security.SecurityManifestCandidate;
import com.identity.domain.security.SecurityManifestCandidateStatus;
import com.identity.domain.security.SecurityManifestReceipt;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.internals.RecordHeaders;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.support.SendResult;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AccountSecurityManifestRedpandaFlowTest {

    private static final String TOPIC = "grab.events.v1";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    ServiceSharedConfiguration.class,
                    AccountBusConfig.class,
                    AccountRedpandaEventContractsConfig.class,
                    IdentitySecurityManifestRegistrationListener.class,
                    RegisterSecurityManifestCommandHandler.class,
                    RevalidateSecurityManifestCommandHandler.class,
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
                    "redpanda.consumer.auto-startup=false",
                    "redpanda.consumer.subscribed-events="
                            + AccountRedpandaEventContractsConfig.IDENTITY_SECURITY_MANIFEST_DECLARED + ","
                            + AccountRedpandaEventContractsConfig.MERCHANT_SECURITY_MANIFEST_DECLARED + ","
                            + AccountRedpandaEventContractsConfig.CATALOG_SECURITY_MANIFEST_DECLARED + ","
                            + AccountRedpandaEventContractsConfig.INVENTORY_SECURITY_MANIFEST_DECLARED + ","
                            + AccountRedpandaEventContractsConfig.SALES_CHANNEL_SECURITY_MANIFEST_DECLARED,
                    "redpanda.consumer.ignored-events=ignored.other.event"
            );

    @Test
    void processesAllFiveSecurityManifestsEndToEndThroughRedpandaAndActivatesSecurityCatalog() {
        contextRunner.run(context -> {
            OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
            RecordingStringKafkaTemplate kafkaTemplate = context.getBean(RecordingStringKafkaTemplate.class);
            RedpandaConsumerListener listener = context.getBean(RedpandaConsumerListener.class);
            InMemoryIdentityStore store = context.getBean(InMemoryIdentityStore.class);

            SecurityManifest identityManifest = new SecurityManifest(
                    "identity",
                    1,
                    List.of(new ScopeDeclaration("identity.platform", "global")),
                    List.of(new AuthorityDefinition("IDENTITY_ADMIN", "Identity Admin", "Manage identity")),
                    List.of()
            );
            SecurityManifest merchantManifest = new SecurityManifest(
                    "merchant",
                    1,
                    List.of(new ScopeDeclaration("merchant.account", "identity.platform")),
                    List.of(new AuthorityDefinition("MERCHANT_MANAGE", "Merchant Manage", "Manage merchant")),
                    List.of(new SecurityDependency("identity.platform", 1))
            );
            SecurityManifest catalogManifest = new SecurityManifest(
                    "catalog",
                    1,
                    List.of(),
                    List.of(new AuthorityDefinition("CATALOG_WRITE", "Catalog Write", "Manage catalog")),
                    List.of(new SecurityDependency("merchant.account", 1))
            );
            SecurityManifest inventoryManifest = new SecurityManifest(
                    "inventory",
                    1,
                    List.of(),
                    List.of(new AuthorityDefinition("INVENTORY_WRITE", "Inventory Write", "Manage inventory")),
                    List.of(new SecurityDependency("merchant.account", 1))
            );
            SecurityManifest salesChannelManifest = new SecurityManifest(
                    "saleschannel",
                    1,
                    List.of(),
                    List.of(new AuthorityDefinition("CHANNEL_WRITE", "Channel Write", "Manage channels")),
                    List.of(new SecurityDependency("merchant.account", 1))
            );

            List<Event> outboundEvents = List.of(
                    new IdentitySecurityManifestDeclaredIntegrationEvent(identityManifest, "evt-id-1"),
                    new MerchantSecurityManifestDeclaredIntegrationEvent(merchantManifest, "evt-merch-1"),
                    new CatalogSecurityManifestDeclaredIntegrationEvent(catalogManifest, "evt-cat-1"),
                    new InventorySecurityManifestDeclaredIntegrationEvent(inventoryManifest, "evt-inv-1"),
                    new SalesChannelSecurityManifestDeclaredIntegrationEvent(salesChannelManifest, "evt-sc-1")
            );

            for (Event event : outboundEvents) {
                dispatchWithOutboxContext(dispatcher, event, UUID.randomUUID());
            }

            List<ProducerRecord<String, String>> produced = kafkaTemplate.sentRecords();
            assertThat(produced).hasSize(5);

            for (int index = 0; index < produced.size(); index++) {
                ProducerRecord<String, String> record = produced.get(index);
                assertThat(record.topic()).isEqualTo(TOPIC);
                AtomicBoolean acked = new AtomicBoolean(false);
                listener.onMessage(toConsumerRecord(record, index), () -> acked.set(true));
                assertThat(acked).isTrue();
            }

            SecurityCatalog catalog = store.catalog();
            assertThat(catalog.findModule("identity")).isPresent();
            assertThat(catalog.findModule("merchant")).isPresent();
            assertThat(catalog.findModule("catalog")).isPresent();
            assertThat(catalog.findModule("inventory")).isPresent();
            assertThat(catalog.findModule("saleschannel")).isPresent();
            assertThat(catalog.findAuthority("IDENTITY_ADMIN")).isPresent();
            assertThat(catalog.findAuthority("CATALOG_WRITE")).isPresent();
            assertThat(catalog.findAuthority("CHANNEL_WRITE")).isPresent();
            assertThat(store.processedCount()).isEqualTo(5);
        });
    }

    @Test
    void waitsForDependencyWhenOutOfOrderAndActivatesOnRevalidation() {
        contextRunner.run(context -> {
            OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
            RecordingStringKafkaTemplate kafkaTemplate = context.getBean(RecordingStringKafkaTemplate.class);
            RedpandaConsumerListener listener = context.getBean(RedpandaConsumerListener.class);
            CommandBus commandBus = context.getBean("accountCommandBus", CommandBus.class);
            InMemoryIdentityStore store = context.getBean(InMemoryIdentityStore.class);

            SecurityManifest catalogManifest = new SecurityManifest(
                    "catalog",
                    1,
                    List.of(),
                    List.of(new AuthorityDefinition("CATALOG_READ", "Catalog Read", "Read catalog")),
                    List.of(new SecurityDependency("merchant.account", 1))
            );
            SecurityManifest identityManifest = new SecurityManifest(
                    "identity",
                    1,
                    List.of(new ScopeDeclaration("identity.platform", "global")),
                    List.of(new AuthorityDefinition("IDENTITY_ADMIN", "Identity Admin", "Manage identity")),
                    List.of()
            );
            SecurityManifest merchantManifest = new SecurityManifest(
                    "merchant",
                    1,
                    List.of(new ScopeDeclaration("merchant.account", "identity.platform")),
                    List.of(new AuthorityDefinition("MERCHANT_READ", "Merchant Read", "Read merchant")),
                    List.of(new SecurityDependency("identity.platform", 1))
            );

            dispatchWithOutboxContext(dispatcher,
                    new CatalogSecurityManifestDeclaredIntegrationEvent(catalogManifest, "evt-cat-early"),
                    UUID.randomUUID());
            ProducerRecord<String, String> earlyCatalogRecord = kafkaTemplate.sentRecords().get(0);
            listener.onMessage(toConsumerRecord(earlyCatalogRecord, 0L), () -> {});

            SecurityManifestCandidate waitingCandidate = store.findRevision("catalog", 1).orElseThrow();
            assertThat(waitingCandidate.status()).isEqualTo(SecurityManifestCandidateStatus.WAITING_DEPENDENCY);
            assertThat(store.catalog().findModule("catalog")).isEmpty();

            dispatchWithOutboxContext(dispatcher,
                    new IdentitySecurityManifestDeclaredIntegrationEvent(identityManifest, "evt-id-1"),
                    UUID.randomUUID());
            dispatchWithOutboxContext(dispatcher,
                    new MerchantSecurityManifestDeclaredIntegrationEvent(merchantManifest, "evt-merch-1"),
                    UUID.randomUUID());

            listener.onMessage(toConsumerRecord(kafkaTemplate.sentRecords().get(1), 1L), () -> {});
            listener.onMessage(toConsumerRecord(kafkaTemplate.sentRecords().get(2), 2L), () -> {});

            RegisterSecurityManifestResult revalidated = commandBus.dispatch(
                    new RevalidateSecurityManifestCommand("catalog", 1)
            );
            assertThat(revalidated.newlyActivated()).isTrue();
            assertThat(store.catalog().findModule("catalog")).isPresent();
            assertThat(store.catalog().findAuthority("CATALOG_READ")).isPresent();
        });
    }

    @Test
    void deduplicatesRepeatedEventIdRollsBackFailuresAndAppliesMessageFiltering() {
        contextRunner.run(context -> {
            OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
            RecordingStringKafkaTemplate kafkaTemplate = context.getBean(RecordingStringKafkaTemplate.class);
            RedpandaConsumerListener listener = context.getBean(RedpandaConsumerListener.class);
            InMemoryIdentityStore store = context.getBean(InMemoryIdentityStore.class);
            LocalRoleDeclarationCapture localRoleListener = context.getBean(LocalRoleDeclarationCapture.class);

            SecurityManifest identityManifest = new SecurityManifest(
                    "identity",
                    1,
                    List.of(new ScopeDeclaration("identity.platform", "global")),
                    List.of(new AuthorityDefinition("IDENTITY_ADMIN", "Identity Admin", "Manage identity")),
                    List.of()
            );
            UUID manifestEventId = UUID.randomUUID();
            dispatchWithOutboxContext(dispatcher,
                    new IdentitySecurityManifestDeclaredIntegrationEvent(identityManifest, "evt-id-dup"),
                    manifestEventId);
            ProducerRecord<String, String> producedManifest = kafkaTemplate.sentRecords().get(0);

            store.failNextCatalogLoad();
            AtomicBoolean failedAck = new AtomicBoolean(false);
            assertThatThrownBy(() -> listener.onMessage(toConsumerRecord(producedManifest, 0L), () -> failedAck.set(true)))
                    .isInstanceOf(IllegalStateException.class)
                    .hasMessageContaining("Simulated catalog failure");
            assertThat(failedAck).isFalse();
            assertThat(store.processedCount()).isEqualTo(0);

            AtomicBoolean firstSuccessAck = new AtomicBoolean(false);
            listener.onMessage(toConsumerRecord(producedManifest, 0L), () -> firstSuccessAck.set(true));
            assertThat(firstSuccessAck).isTrue();
            assertThat(store.processedCount()).isEqualTo(1);
            assertThat(store.registrationCalls()).isEqualTo(1);

            AtomicBoolean duplicateAck = new AtomicBoolean(false);
            listener.onMessage(toConsumerRecord(producedManifest, 0L), () -> duplicateAck.set(true));
            assertThat(duplicateAck).isTrue();
            assertThat(store.processedCount()).isEqualTo(1);
            assertThat(store.registrationCalls()).isEqualTo(1);

            AtomicBoolean ignoredAck = new AtomicBoolean(false);
            listener.onMessage(syntheticRecord("ignored.other.event", 1), () -> ignoredAck.set(true));
            assertThat(ignoredAck).isTrue();

            AtomicBoolean rejectedAck = new AtomicBoolean(false);
            assertThatThrownBy(() -> listener.onMessage(syntheticRecord("unknown.other.event", 1), () -> rejectedAck.set(true)))
                    .isInstanceOf(UnsupportedBrokerMessageException.class);
            assertThat(rejectedAck).isFalse();

            RoleDeclaration roleDeclaration = new RoleDeclaration(
                    "merchant",
                    "OWNER",
                    "merchant",
                    1,
                    Map.of("merchant", 1),
                    List.of()
            );
            MerchantRoleDeclarationDeclaredIntegrationEvent localRoleEvent =
                    new MerchantRoleDeclarationDeclaredIntegrationEvent(roleDeclaration, "evt-role-1");
            int sentBeforeLocal = kafkaTemplate.sentRecords().size();
            dispatchWithOutboxContext(dispatcher, localRoleEvent, UUID.randomUUID());
            assertThat(kafkaTemplate.sentRecords()).hasSize(sentBeforeLocal);
            assertThat(localRoleListener.receivedEvents()).hasSize(1);
        });
    }

    private static void dispatchWithOutboxContext(
            OutboxEventDispatcher dispatcher,
            Event event,
            UUID eventId
    ) {
        JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
        SerializedEvent serialized = serializer.serialize(event);
        Instant occurredAt = Instant.parse("2026-12-03T12:00:00Z");
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                serialized.eventType(),
                "SecurityManifest",
                null,
                serialized.eventVersion(),
                occurredAt,
                serialized.payload(),
                serialized.headers()
        );
        OutboxDeliveryContext.run(metadata, () -> dispatcher.dispatch(event));
    }

    private static ConsumerRecord<String, byte[]> toConsumerRecord(ProducerRecord<String, String> produced, long offset) {
        byte[] payloadBytes = produced.value().getBytes(StandardCharsets.UTF_8);
        return new ConsumerRecord<>(
                produced.topic(),
                0,
                offset,
                produced.timestamp(),
                TimestampType.CREATE_TIME,
                0,
                payloadBytes.length,
                produced.key(),
                payloadBytes,
                produced.headers(),
                Optional.empty()
        );
    }

    private static ConsumerRecord<String, byte[]> syntheticRecord(String eventType, int schemaVersion) {
        RecordHeaders headers = new RecordHeaders();
        headers.add(BrokerHeaders.EVENT_ID, UUID.randomUUID().toString().getBytes(StandardCharsets.UTF_8));
        headers.add(BrokerHeaders.EVENT_TYPE, eventType.getBytes(StandardCharsets.UTF_8));
        headers.add(BrokerHeaders.SCHEMA_VERSION, Integer.toString(schemaVersion).getBytes(StandardCharsets.UTF_8));
        headers.add(BrokerHeaders.OCCURRED_AT, Instant.now().toString().getBytes(StandardCharsets.UTF_8));
        byte[] payload = "{}".getBytes(StandardCharsets.UTF_8);
        return new ConsumerRecord<>(TOPIC, 0, 99L, 0L, TimestampType.CREATE_TIME, 0, payload.length, "key", payload, headers, Optional.empty());
    }

    @Configuration(proxyBeanMethods = false)
    static class TestSupportConfig {

        @Bean
        RecordingStringKafkaTemplate redpandaKafkaTemplate() {
            return new RecordingStringKafkaTemplate();
        }

        @Bean
        InboundMessageReader redpandaInboundMessageReader() {
            Instant fixedNow = Instant.parse("2026-12-03T12:05:00Z");
            Clock fixedClock = Clock.fixed(fixedNow, ZoneOffset.UTC);
            Duration replayWindow = Duration.ofDays(7);
            return new InboundMessageReader(replayWindow, fixedClock);
        }

        @Bean
        InMemoryIdentityStore inMemoryIdentityStore() {
            return new InMemoryIdentityStore();
        }

        @Bean("identityTransactionManager")
        PlatformTransactionManager identityTransactionManager(InMemoryIdentityStore store) {
            return store.transactionManager();
        }

        @Bean("identityProcessedEventRepository")
        ProcessedEventRepository identityProcessedEventRepository(InMemoryIdentityStore store) {
            return store.processedEventRepository();
        }

        @Bean
        EventDeliveryIdPort identityEventDeliveryIdPort() {
            return () -> OutboxDeliveryContext.currentEventId()
                    .orElseThrow(() -> new IllegalStateException("Missing outbox delivery context"));
        }

        @Bean
        RegisterSecurityManifestService registerSecurityManifestUseCase(
                InMemoryIdentityStore store,
                EventDeliveryIdPort deliveryIds
        ) {
            return new RegisterSecurityManifestService(
                    store.catalogRepository(),
                    store.revisionRepository(),
                    store.inboxRepository(),
                    deliveryIds
            );
        }

        @Bean
        RevalidateSecurityManifestUseCase revalidateSecurityManifestUseCase(
                InMemoryIdentityStore store,
                RegisterSecurityManifestService registration
        ) {
            return new RevalidateSecurityManifestService(
                    store.catalogRepository(),
                    store.revisionRepository(),
                    registration
            );
        }

        @Bean
        LocalRoleDeclarationCapture localRoleDeclarationCapture() {
            return new LocalRoleDeclarationCapture();
        }
    }

    static final class LocalRoleDeclarationCapture {

        private final List<RoleDeclarationDeclaredIntegrationEvent> received = new ArrayList<>();

        @EventListener
        public void onRoleDeclaration(RoleDeclarationDeclaredIntegrationEvent event) {
            received.add(event);
        }

        List<RoleDeclarationDeclaredIntegrationEvent> receivedEvents() {
            return received;
        }
    }

    static final class RecordingStringKafkaTemplate extends KafkaTemplate<String, String> {

        private final List<ProducerRecord<String, String>> sent = new ArrayList<>();

        @SuppressWarnings("unchecked")
        RecordingStringKafkaTemplate() {
            super((ProducerFactory<String, String>) () -> null);
        }

        @Override
        public CompletableFuture<SendResult<String, String>> send(ProducerRecord<String, String> record) {
            sent.add(record);
            return CompletableFuture.completedFuture(null);
        }

        List<ProducerRecord<String, String>> sentRecords() {
            return sent;
        }
    }

    static final class InMemoryIdentityStore {

        private final Set<String> committedInboxKeys = new HashSet<>();
        private final ThreadLocal<Set<String>> pendingInboxKeys = new ThreadLocal<>();
        private SecurityCatalog catalog = SecurityCatalog.rehydrate(
                new CommonId("security-catalog-1"),
                0L,
                List.of(),
                List.of(),
                List.of()
        );
        private final Map<String, SecurityManifestCandidate> revisions = new HashMap<>();
        private final Map<String, SecurityManifestReceipt> receipts = new HashMap<>();
        private boolean failNextCatalogLoad;
        private int registrationCalls;

        SecurityCatalog catalog() {
            return catalog;
        }

        Optional<SecurityManifestCandidate> findRevision(String moduleKey, int revision) {
            return Optional.ofNullable(revisions.get(moduleKey + ":" + revision));
        }

        int processedCount() {
            return committedInboxKeys.size();
        }

        int registrationCalls() {
            return registrationCalls;
        }

        void incrementRegistrationCalls() {
            registrationCalls++;
        }

        void failNextCatalogLoad() {
            failNextCatalogLoad = true;
        }

        PlatformTransactionManager transactionManager() {
            return new PlatformTransactionManager() {
                @Override
                public TransactionStatus getTransaction(TransactionDefinition definition) {
                    if (pendingInboxKeys.get() == null) {
                        pendingInboxKeys.set(new HashSet<>());
                    }
                    return new SimpleTransactionStatus();
                }

                @Override
                public void commit(TransactionStatus status) {
                    Set<String> pending = pendingInboxKeys.get();
                    if (pending != null) {
                        committedInboxKeys.addAll(pending);
                        pendingInboxKeys.remove();
                    }
                }

                @Override
                public void rollback(TransactionStatus status) {
                    pendingInboxKeys.remove();
                }
            };
        }

        ProcessedEventRepository processedEventRepository() {
            return new ProcessedEventRepository() {
                @Override
                public boolean markProcessed(String consumer, UUID eventId) {
                    String key = consumer + ":" + eventId;
                    if (committedInboxKeys.contains(key)) {
                        return false;
                    }
                    Set<String> pending = pendingInboxKeys.get();
                    if (pending != null) {
                        return pending.add(key);
                    }
                    return committedInboxKeys.add(key);
                }

                @Override
                public int deleteProcessedBefore(Instant cutoff, int limit) {
                    return 0;
                }
            };
        }

        SecurityCatalogRepository catalogRepository() {
            return new SecurityCatalogRepository() {
                @Override
                public boolean ensureInitialized(boolean creationAllowed) {
                    return true;
                }

                @Override
                public SecurityCatalog loadForUpdate() {
                    if (failNextCatalogLoad) {
                        failNextCatalogLoad = false;
                        throw new IllegalStateException("Simulated catalog failure");
                    }
                    incrementRegistrationCalls();
                    return catalog;
                }

                @Override
                public void save(SecurityCatalog updatedCatalog) {
                    catalog = updatedCatalog;
                }
            };
        }

        SecurityManifestRevisionRepository revisionRepository() {
            return new SecurityManifestRevisionRepository() {
                @Override
                public Optional<SecurityManifestCandidate> find(String moduleKey, int revision) {
                    return Optional.ofNullable(revisions.get(moduleKey + ":" + revision));
                }

                @Override
                public int highestAcceptedRevision(String moduleKey) {
                    return revisions.values().stream()
                            .filter(candidate -> candidate.manifest().moduleKey().equals(moduleKey))
                            .filter(candidate -> candidate.status() == SecurityManifestCandidateStatus.APPLIED)
                            .mapToInt(candidate -> candidate.manifest().securityRevision())
                            .max()
                            .orElse(0);
                }

                @Override
                public void save(SecurityManifestCandidate candidate) {
                    String key = candidate.manifest().moduleKey() + ":" + candidate.manifest().securityRevision();
                    revisions.put(key, candidate);
                }
            };
        }

        SecurityManifestInboxRepository inboxRepository() {
            return new SecurityManifestInboxRepository() {
                @Override
                public Optional<SecurityManifestReceipt> find(String eventId) {
                    return Optional.ofNullable(receipts.get(eventId));
                }

                @Override
                public void save(SecurityManifestReceipt receipt) {
                    receipts.put(receipt.eventId(), receipt);
                }

                @Override
                public void recordConflict(String eventId, SecurityManifest manifest, String suppliedDigest, String errorCode) {
                    SecurityManifestReceipt conflict = new SecurityManifestReceipt(
                            eventId,
                            manifest.moduleKey(),
                            manifest.securityRevision(),
                            suppliedDigest,
                            SecurityManifestCandidateStatus.QUARANTINED,
                            errorCode
                    );
                    receipts.put(eventId, conflict);
                }
            };
        }
    }
}
