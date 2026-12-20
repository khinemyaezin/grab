package com.grab.service.account.internal.config;

import com.grab.framework.domain.Event;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.SerializedEvent;
import com.grab.framework.scheduling.SingletonJobExecutor;
import com.grab.security.core.AuthorityDefinition;
import com.grab.security.core.ScopeDeclaration;
import com.grab.security.core.SecurityManifest;
import com.grab.security.core.role.RoleDeclaration;
import com.grab.security.core.role.RolePermissionReference;
import com.grab.outbox.redpanda.adapter.OutboxRedpandaAutoConfiguration;
import com.grab.redpanda.adapter.config.RedpandaAdapterConfiguration;
import com.grab.redpanda.adapter.consumer.InboundMessageReader;
import com.grab.redpanda.adapter.consumer.RedpandaConsumerListener;
import com.grab.scheduling.infrastructure.LocalSingletonJobExecutor;
import com.grab.service.account.identity.internal.adapter.inbound.event.IdentityRoleDeclarationRegistrationListener;
import com.grab.service.account.identity.internal.adapter.inbound.event.IdentityRoleDeclarationRevalidationScheduler;
import com.grab.service.account.identity.internal.adapter.inbound.event.IdentitySecurityManifestRegistrationListener;
import com.grab.service.account.identity.internal.command.handler.RegisterRoleDeclarationCommandHandler;
import com.grab.service.account.identity.internal.command.handler.RegisterSecurityManifestCommandHandler;
import com.grab.service.account.identity.internal.query.handler.ListWaitingRoleDeclarationsQueryHandler;
import com.grab.service.contract.event.account.identity.IdentitySecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantRoleDeclarationDeclaredIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.catalog.CatalogSecurityManifestDeclaredIntegrationEvent;
import com.grab.service.contract.event.merchandising.inventory.InventorySecurityManifestDeclaredIntegrationEvent;
import com.identity.application.model.read.RoleDeclarationStatusView;
import com.identity.application.model.read.WaitingRoleDeclarationView;
import com.identity.application.port.inbound.ListWaitingRoleDeclarationsUseCase;
import com.identity.application.port.inbound.RegisterRoleDeclarationUseCase;
import com.identity.application.port.inbound.RegisterSecurityManifestUseCase;
import com.identity.application.port.outbound.EventDeliveryIdPort;
import com.identity.application.port.outbound.RoleDeclarationQueryPort;
import com.identity.application.service.ListWaitingRoleDeclarationsService;
import com.identity.application.service.RegisterRoleDeclarationService;
import com.identity.application.service.RegisterSecurityManifestService;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.port.outbound.AuthorityRepository;
import com.identity.domain.port.outbound.RoleDeclarationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SecurityManifestInboxRepository;
import com.identity.domain.port.outbound.SecurityManifestRevisionRepository;
import com.identity.domain.security.RoleDeclarationCandidate;
import com.identity.domain.security.RoleDeclarationCandidateStatus;
import com.identity.domain.security.RoleDeclarationReceipt;
import com.identity.domain.security.RoleDeclarationState;
import com.identity.domain.security.SecurityManifestCandidate;
import com.identity.domain.security.SecurityManifestCandidateStatus;
import com.identity.domain.security.SecurityManifestReceipt;
import com.merchant.application.security.MerchantAdminAccessProfile;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.header.Headers;
import org.apache.kafka.common.record.TimestampType;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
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
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class AccountRoleDeclarationFlowTest {

    private static final String TOPIC = "grab.events.v1";

    private final ApplicationContextRunner contextRunner = new ApplicationContextRunner()
            .withUserConfiguration(
                    ServiceSharedConfiguration.class,
                    AccountBusConfig.class,
                    AccountRedpandaEventContractsConfig.class,
                    IdentityRoleDeclarationRegistrationListener.class,
                    IdentitySecurityManifestRegistrationListener.class,
                    IdentityRoleDeclarationRevalidationScheduler.class,
                    RegisterRoleDeclarationCommandHandler.class,
                    RegisterSecurityManifestCommandHandler.class,
                    ListWaitingRoleDeclarationsQueryHandler.class,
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
                            + AccountRedpandaEventContractsConfig.SALES_CHANNEL_SECURITY_MANIFEST_DECLARED
            );

    @Test
    void reconcilesMerchantAdminAuthoritiesAfterLateManifestsArriveViaRevalidationScheduler() {
        contextRunner.run(context -> {
            OutboxEventDispatcher dispatcher = context.getBean(OutboxEventDispatcher.class);
            RecordingStringKafkaTemplate kafkaTemplate = context.getBean(RecordingStringKafkaTemplate.class);
            RedpandaConsumerListener listener = context.getBean(RedpandaConsumerListener.class);
            IdentityRoleDeclarationRevalidationScheduler scheduler =
                    context.getBean(IdentityRoleDeclarationRevalidationScheduler.class);
            InMemoryRoleStore store = context.getBean(InMemoryRoleStore.class);

            RoleDeclaration merchantAdminDeclaration = MerchantAdminAccessProfile.DECLARATION;
            UUID firstRoleEventId = UUID.randomUUID();
            String firstRoleEventIdValue = firstRoleEventId.toString();
            MerchantRoleDeclarationDeclaredIntegrationEvent firstRoleEvent =
                    new MerchantRoleDeclarationDeclaredIntegrationEvent(
                            merchantAdminDeclaration, firstRoleEventIdValue);

            dispatchWithOutboxContext(dispatcher, firstRoleEvent, firstRoleEventId);

            List<ProducerRecord<String, String>> initialSentRecords = kafkaTemplate.sentRecords();
            assertThat(initialSentRecords).isEmpty();
            boolean processed = store.isProcessed("identity.register-role-declaration", firstRoleEventId);
            assertThat(processed).isTrue();

            Role pendingRole = store.findRole("MERCHANT_ADMIN").orElseThrow();
            RoleKind pendingKind = pendingRole.getKind();
            boolean pendingActive = pendingRole.isActive();
            boolean pendingAssignable = pendingRole.isAssignable();
            Set<Authority> pendingAuthorities = pendingRole.getAuthorities();
            assertThat(pendingKind).isEqualTo(RoleKind.SYSTEM);
            assertThat(pendingActive).isFalse();
            assertThat(pendingAssignable).isFalse();
            assertThat(pendingAuthorities).isEmpty();

            RoleDeclarationCandidate waitingCandidate = store.findCandidate("merchant", "MERCHANT_ADMIN", 3)
                    .orElseThrow();
            RoleDeclarationCandidateStatus waitingStatus = waitingCandidate.status();
            assertThat(waitingStatus).isEqualTo(RoleDeclarationCandidateStatus.WAITING_DEPENDENCY);
            RoleDeclarationState initialState = store.findState("MERCHANT_ADMIN").orElseThrow();
            int initialAppliedRevision = initialState.appliedRevision();
            assertThat(initialAppliedRevision).isZero();

            dispatchWithOutboxContext(dispatcher, firstRoleEvent, firstRoleEventId);
            Role afterDuplicateRole = store.findRole("MERCHANT_ADMIN").orElseThrow();
            Set<Authority> afterDuplicateAuthorities = afterDuplicateRole.getAuthorities();
            assertThat(afterDuplicateAuthorities).isEmpty();

            SecurityManifest identity = identityManifest();
            SecurityManifest merchant = merchantManifest();
            SecurityManifest catalog = catalogManifest();
            SecurityManifest inventory = inventoryManifest();
            SecurityManifest salesChannel = salesChannelManifest();
            List<Event> manifests = List.of(
                    new IdentitySecurityManifestDeclaredIntegrationEvent(identity, "evt-id-1"),
                    new MerchantSecurityManifestDeclaredIntegrationEvent(merchant, "evt-mer-1"),
                    new CatalogSecurityManifestDeclaredIntegrationEvent(catalog, "evt-cat-1"),
                    new InventorySecurityManifestDeclaredIntegrationEvent(inventory, "evt-inv-1"),
                    new SalesChannelSecurityManifestDeclaredIntegrationEvent(salesChannel, "evt-sc-1")
            );
            for (Event manifestEvent : manifests) {
                UUID manifestEventId = UUID.randomUUID();
                dispatchWithOutboxContext(dispatcher, manifestEvent, manifestEventId);
            }

            List<ProducerRecord<String, String>> producedRecords = kafkaTemplate.sentRecords();
            assertThat(producedRecords).hasSize(5);
            for (int index = 0; index < producedRecords.size(); index++) {
                ProducerRecord<String, String> produced = producedRecords.get(index);
                ConsumerRecord<String, byte[]> record = toConsumerRecord(produced, index);
                listener.onMessage(record, () -> {
                });
            }

            UUID repairRoleEventId = UUID.randomUUID();
            String repairRoleEventIdValue = repairRoleEventId.toString();
            MerchantRoleDeclarationDeclaredIntegrationEvent repairRoleEvent =
                    new MerchantRoleDeclarationDeclaredIntegrationEvent(
                            merchantAdminDeclaration, repairRoleEventIdValue);
            dispatchWithOutboxContext(dispatcher, repairRoleEvent, repairRoleEventId);
            Role afterRepairRole = store.findRole("MERCHANT_ADMIN").orElseThrow();
            Set<Authority> afterRepairAuthorities = afterRepairRole.getAuthorities();
            assertThat(afterRepairAuthorities).isEmpty();

            scheduler.revalidate();

            Role reconciledRole = store.findRole("MERCHANT_ADMIN").orElseThrow();
            boolean reconciledActive = reconciledRole.isActive();
            boolean reconciledAssignable = reconciledRole.isAssignable();
            assertThat(reconciledActive).isTrue();
            assertThat(reconciledAssignable).isTrue();
            Set<Authority> reconciledAuthorities = reconciledRole.getAuthorities();
            Set<String> reconciledCodes = reconciledAuthorities.stream()
                    .map(Authority::getCode)
                    .collect(Collectors.toSet());
            List<RolePermissionReference> declaredPermissions = merchantAdminDeclaration.permissions();
            Set<String> expectedCodes = declaredPermissions.stream()
                    .map(RolePermissionReference::code)
                    .collect(Collectors.toSet());
            assertThat(reconciledCodes).isEqualTo(expectedCodes);

            RoleDeclarationCandidate appliedCandidate = store.findCandidate("merchant", "MERCHANT_ADMIN", 3)
                    .orElseThrow();
            RoleDeclarationCandidateStatus appliedStatus = appliedCandidate.status();
            assertThat(appliedStatus).isEqualTo(RoleDeclarationCandidateStatus.APPLIED);

            RoleDeclarationReceipt firstReceipt = store.findReceipt(firstRoleEventIdValue).orElseThrow();
            RoleDeclarationCandidateStatus receiptStatus = firstReceipt.status();
            assertThat(receiptStatus).isEqualTo(RoleDeclarationCandidateStatus.APPLIED);

            RoleDeclarationState finalState = store.findState("MERCHANT_ADMIN").orElseThrow();
            int finalAppliedRevision = finalState.appliedRevision();
            assertThat(finalAppliedRevision).isEqualTo(3);

            List<WaitingRoleDeclarationView> remainingWaiting = store.findWaiting(10);
            assertThat(remainingWaiting).isEmpty();
        });
    }

    private static SecurityManifest identityManifest() {
        ScopeDeclaration platformScope = new ScopeDeclaration("identity.platform", "global");
        AuthorityDefinition identityAdmin = new AuthorityDefinition(
                "IDENTITY_ADMIN", "Identity Admin", "Manage identity");
        AuthorityDefinition accessRead = new AuthorityDefinition(
                "ACCESS_ASSIGNMENT_READ", "Read assignments", "Read assignments");
        AuthorityDefinition accessWrite = new AuthorityDefinition(
                "ACCESS_ASSIGNMENT_WRITE", "Write assignments", "Write assignments");
        AuthorityDefinition inviteWrite = new AuthorityDefinition(
                "ACCESS_INVITATION_WRITE", "Write invitations", "Write invitations");
        AuthorityDefinition roleRead = new AuthorityDefinition(
                "ROLE_READ", "Read roles", "Read roles");
        AuthorityDefinition roleWrite = new AuthorityDefinition(
                "ROLE_WRITE", "Write roles", "Write roles");
        List<ScopeDeclaration> scopes = List.of(platformScope);
        List<AuthorityDefinition> authorities = List.of(
                identityAdmin, accessRead, accessWrite, inviteWrite, roleRead, roleWrite);
        return new SecurityManifest("identity", 1, scopes, authorities, List.of());
    }

    private static SecurityManifest merchantManifest() {
        ScopeDeclaration merchantScope = new ScopeDeclaration("merchant.account", "identity.platform");
        AuthorityDefinition profileRead = new AuthorityDefinition(
                "MERCHANT_PROFILE_READ", "Read merchant profile", "Read profile");
        AuthorityDefinition profileWrite = new AuthorityDefinition(
                "MERCHANT_PROFILE_WRITE", "Write merchant profile", "Write profile");
        AuthorityDefinition storefrontRead = new AuthorityDefinition(
                "MERCHANT_STOREFRONT_READ", "Read storefront", "Read storefront");
        AuthorityDefinition storefrontWrite = new AuthorityDefinition(
                "MERCHANT_STOREFRONT_WRITE", "Write storefront", "Write storefront");
        List<ScopeDeclaration> scopes = List.of(merchantScope);
        List<AuthorityDefinition> authorities = List.of(
                profileRead, profileWrite, storefrontRead, storefrontWrite);
        return new SecurityManifest("merchant", 2, scopes, authorities, List.of());
    }

    private static SecurityManifest catalogManifest() {
        AuthorityDefinition catalogRead = new AuthorityDefinition("CATALOG_READ", "Read catalog", "Read catalog");
        AuthorityDefinition catalogWrite = new AuthorityDefinition("CATALOG_WRITE", "Write catalog", "Write catalog");
        List<AuthorityDefinition> authorities = List.of(catalogRead, catalogWrite);
        return new SecurityManifest("catalog", 2, List.of(), authorities, List.of());
    }

    private static SecurityManifest inventoryManifest() {
        AuthorityDefinition inventoryRead = new AuthorityDefinition(
                "INVENTORY_READ", "Read inventory", "Read inventory");
        AuthorityDefinition inventoryWrite = new AuthorityDefinition(
                "INVENTORY_WRITE", "Write inventory", "Write inventory");
        List<AuthorityDefinition> authorities = List.of(inventoryRead, inventoryWrite);
        return new SecurityManifest("inventory", 2, List.of(), authorities, List.of());
    }

    private static SecurityManifest salesChannelManifest() {
        AuthorityDefinition channelRead = new AuthorityDefinition(
                "SALES_CHANNEL_READ", "Read channel", "Read channel");
        AuthorityDefinition channelWrite = new AuthorityDefinition(
                "SALES_CHANNEL_WRITE", "Write channel", "Write channel");
        AuthorityDefinition keyRead = new AuthorityDefinition(
                "SALES_CHANNEL_KEY_READ", "Read channel keys", "Read channel keys");
        AuthorityDefinition keyWrite = new AuthorityDefinition(
                "SALES_CHANNEL_KEY_WRITE", "Write channel keys", "Write channel keys");
        List<AuthorityDefinition> authorities = List.of(channelRead, channelWrite, keyRead, keyWrite);
        return new SecurityManifest("saleschannel", 3, List.of(), authorities, List.of());
    }

    private static void dispatchWithOutboxContext(
            OutboxEventDispatcher dispatcher,
            Event event,
            UUID eventId
    ) {
        JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
        SerializedEvent serialized = serializer.serialize(event);
        Instant occurredAt = Instant.parse("2026-12-03T12:00:00Z");
        String eventType = serialized.eventType();
        int eventVersion = serialized.eventVersion();
        String payload = serialized.payload();
        String headers = serialized.headers();
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                eventType,
                "RoleDeclaration",
                null,
                eventVersion,
                occurredAt,
                payload,
                headers
        );
        OutboxDeliveryContext.run(metadata, () -> dispatcher.dispatch(event));
    }

    private static ConsumerRecord<String, byte[]> toConsumerRecord(
            ProducerRecord<String, String> produced,
            long offset
    ) {
        String value = produced.value();
        byte[] payloadBytes = value.getBytes(StandardCharsets.UTF_8);
        String topic = produced.topic();
        long timestamp = produced.timestamp();
        String key = produced.key();
        Headers headers = produced.headers();
        return new ConsumerRecord<>(
                topic,
                0,
                offset,
                timestamp,
                TimestampType.CREATE_TIME,
                0,
                payloadBytes.length,
                key,
                payloadBytes,
                headers,
                Optional.empty()
        );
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
        InMemoryRoleStore inMemoryRoleStore() {
            return new InMemoryRoleStore();
        }

        @Bean("identityTransactionManager")
        PlatformTransactionManager identityTransactionManager(InMemoryRoleStore store) {
            return store.transactionManager();
        }

        @Bean("identityProcessedEventRepository")
        ProcessedEventRepository identityProcessedEventRepository(InMemoryRoleStore store) {
            return store.processedEventRepository();
        }

        @Bean("identitySingletonJobExecutor")
        SingletonJobExecutor identitySingletonJobExecutor() {
            return new LocalSingletonJobExecutor();
        }

        @Bean
        EventDeliveryIdPort identityEventDeliveryIdPort() {
            return () -> OutboxDeliveryContext.currentEventId()
                    .orElseThrow(() -> new IllegalStateException("Missing outbox delivery context"));
        }

        @Bean
        RegisterSecurityManifestUseCase registerSecurityManifestUseCase(
                InMemoryRoleStore store,
                EventDeliveryIdPort deliveryIds
        ) {
            SecurityCatalogRepository catalogs = store.catalogRepository();
            SecurityManifestRevisionRepository revisions = store.revisionRepository();
            SecurityManifestInboxRepository inbox = store.inboxRepository();
            return new RegisterSecurityManifestService(catalogs, revisions, inbox, deliveryIds);
        }

        @Bean
        RegisterRoleDeclarationUseCase registerRoleDeclarationUseCase(
                InMemoryRoleStore store,
                EventDeliveryIdPort deliveryIds
        ) {
            SecurityCatalogRepository catalogs = store.catalogRepository();
            RoleRepository roles = store.roleRepository();
            AuthorityRepository authorities = store.authorityRepository();
            RoleDeclarationRepository declarations = store.roleDeclarationRepository();
            IdGenerator idGenerator = store.idGenerator();
            return new RegisterRoleDeclarationService(
                    catalogs, roles, authorities, declarations, idGenerator, deliveryIds);
        }

        @Bean
        ListWaitingRoleDeclarationsUseCase listWaitingRoleDeclarationsUseCase(InMemoryRoleStore store) {
            RoleDeclarationQueryPort queryPort = store.roleDeclarationQueryPort();
            return new ListWaitingRoleDeclarationsService(queryPort);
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

    static final class InMemoryRoleStore {

        private final AtomicInteger sequence = new AtomicInteger(1);
        private final Set<String> committedInboxKeys = new HashSet<>();
        private final ThreadLocal<Set<String>> pendingInboxKeys = new ThreadLocal<>();
        private final Map<String, Role> roles = new HashMap<>();
        private final Map<String, Authority> authorities = new HashMap<>();
        private final Map<CandidateKey, RoleDeclarationCandidate> roleCandidates = new HashMap<>();
        private final Map<String, RoleDeclarationReceipt> roleReceipts = new HashMap<>();
        private final Map<String, RoleDeclarationState> roleStates = new HashMap<>();
        private final Map<String, SecurityManifestCandidate> manifestRevisions = new HashMap<>();
        private final Map<String, SecurityManifestReceipt> manifestReceipts = new HashMap<>();
        private SecurityCatalog catalog = SecurityCatalog.rehydrate(
                new CommonId("security-catalog-1"),
                0L,
                List.of(),
                List.of(),
                List.of()
        );

        boolean isProcessed(String consumer, UUID eventId) {
            String key = consumer + ":" + eventId;
            return committedInboxKeys.contains(key);
        }

        Optional<Role> findRole(String code) {
            Role role = roles.get(code);
            return Optional.ofNullable(role);
        }

        Optional<RoleDeclarationCandidate> findCandidate(String owner, String roleCode, int revision) {
            CandidateKey key = new CandidateKey(owner, roleCode, revision);
            RoleDeclarationCandidate candidate = roleCandidates.get(key);
            return Optional.ofNullable(candidate);
        }

        Optional<RoleDeclarationReceipt> findReceipt(String eventId) {
            RoleDeclarationReceipt receipt = roleReceipts.get(eventId);
            return Optional.ofNullable(receipt);
        }

        Optional<RoleDeclarationState> findState(String roleCode) {
            RoleDeclarationState state = roleStates.get(roleCode);
            return Optional.ofNullable(state);
        }

        List<WaitingRoleDeclarationView> findWaiting(int limit) {
            RoleDeclarationQueryPort queryPort = roleDeclarationQueryPort();
            return queryPort.findWaiting(limit);
        }

        IdGenerator idGenerator() {
            return new IdGenerator() {
                @Override
                public Id generateId() {
                    int next = sequence.getAndIncrement();
                    return new CommonId("id-" + next);
                }

                @Override
                public Id convertIdFrom(String id) {
                    return new CommonId(id);
                }
            };
        }

        PlatformTransactionManager transactionManager() {
            return new PlatformTransactionManager() {
                @Override
                public TransactionStatus getTransaction(TransactionDefinition definition) {
                    Set<String> pending = pendingInboxKeys.get();
                    if (pending == null) {
                        Set<String> created = new HashSet<>();
                        pendingInboxKeys.set(created);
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
                    boolean alreadyCommitted = committedInboxKeys.contains(key);
                    if (alreadyCommitted) {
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
                    return catalog;
                }

                @Override
                public void save(SecurityCatalog updatedCatalog) {
                    catalog = updatedCatalog;
                    Optional<SecurityManifest> activated = updatedCatalog.activatedManifest();
                    activated.ifPresent(manifest -> saveActivatedAuthorities(manifest));
                }
            };
        }

        private void saveActivatedAuthorities(SecurityManifest manifest) {
            String moduleKey = manifest.moduleKey();
            IdGenerator generator = idGenerator();
            List<AuthorityDefinition> definitions = manifest.authorities();
            for (AuthorityDefinition definition : definitions) {
                Id authorityId = generator.generateId();
                String code = definition.code();
                String name = definition.name();
                String description = definition.description();
                Authority authority = Authority.create(authorityId, code, moduleKey, name, description);
                authorities.put(code, authority);
            }
        }

        RoleRepository roleRepository() {
            return new RoleRepository() {
                @Override
                public Optional<Role> findByUuid(Id id) {
                    return roles.values().stream().filter(r -> r.getId().equals(id)).findFirst();
                }

                @Override
                public Optional<Role> findByCode(String code) {
                    Role role = roles.get(code);
                    return Optional.ofNullable(role);
                }

                @Override
                public Optional<Role> findByCodeAndScope(String code, com.identity.domain.valueobject.AccessScope scope) {
                    return scope == null ? findByCode(code) : Optional.empty();
                }

                @Override
                public Set<Role> findByCodes(Set<String> codes) {
                    return codes.stream()
                            .map(roles::get)
                            .filter(Objects::nonNull)
                            .collect(Collectors.toSet());
                }

                @Override
                public Role save(Role role) {
                    String code = role.getCode();
                    roles.put(code, role);
                    return role;
                }

                @Override
                public void delete(Role role) {
                    roles.remove(role.getCode());
                }
            };
        }

        AuthorityRepository authorityRepository() {
            return new AuthorityRepository() {
                @Override
                public Set<Authority> findActiveByCodes(Set<String> codes) {
                    return codes.stream()
                            .map(authorities::get)
                            .filter(Objects::nonNull)
                            .filter(Authority::isActive)
                            .collect(Collectors.toSet());
                }

                @Override
                public void upsertAll(List<Authority> values) {
                    for (Authority value : values) {
                        String code = value.getCode();
                        authorities.put(code, value);
                    }
                }
            };
        }

        RoleDeclarationRepository roleDeclarationRepository() {
            return new RoleDeclarationRepository() {
                @Override
                public Optional<RoleDeclarationCandidate> findCandidate(String owner, String roleCode, int revision) {
                    CandidateKey key = new CandidateKey(owner, roleCode, revision);
                    RoleDeclarationCandidate candidate = roleCandidates.get(key);
                    return Optional.ofNullable(candidate);
                }

                @Override
                public int highestAcceptedRevision(String owner, String roleCode) {
                    return roleCandidates.values().stream()
                            .filter(candidate -> matchesOwnerAndRole(candidate, owner, roleCode))
                            .filter(InMemoryRoleStore::isAcceptedCandidate)
                            .mapToInt(candidate -> candidate.declaration().declarationRevision())
                            .max()
                            .orElse(0);
                }

                @Override
                public void saveCandidate(RoleDeclarationCandidate candidate) {
                    RoleDeclaration declaration = candidate.declaration();
                    String owner = declaration.owner();
                    String roleCode = declaration.roleCode();
                    int revision = declaration.declarationRevision();
                    CandidateKey key = new CandidateKey(owner, roleCode, revision);
                    roleCandidates.put(key, candidate);
                }

                @Override
                public Optional<RoleDeclarationReceipt> findReceipt(String eventId) {
                    RoleDeclarationReceipt receipt = roleReceipts.get(eventId);
                    return Optional.ofNullable(receipt);
                }

                @Override
                public void saveReceipt(RoleDeclarationReceipt receipt) {
                    String eventId = receipt.eventId();
                    roleReceipts.put(eventId, receipt);
                }

                @Override
                public Optional<RoleDeclarationState> findState(String roleCode) {
                    RoleDeclarationState state = roleStates.get(roleCode);
                    return Optional.ofNullable(state);
                }

                @Override
                public void saveState(RoleDeclarationState state) {
                    String roleCode = state.roleCode();
                    roleStates.put(roleCode, state);
                }

                @Override
                public void recordConflict(
                        String eventId,
                        String owner,
                        String roleCode,
                        int revision,
                        String suppliedDigest,
                        String existingDigest,
                        String payload,
                        String reason
                ) {
                }
            };
        }

        private static boolean matchesOwnerAndRole(
                RoleDeclarationCandidate candidate,
                String owner,
                String roleCode
        ) {
            RoleDeclaration declaration = candidate.declaration();
            String candidateOwner = declaration.owner();
            String candidateRoleCode = declaration.roleCode();
            return candidateOwner.equals(owner) && candidateRoleCode.equals(roleCode);
        }

        private static boolean isAcceptedCandidate(RoleDeclarationCandidate candidate) {
            RoleDeclarationCandidateStatus status = candidate.status();
            return status == RoleDeclarationCandidateStatus.RECEIVED
                    || status == RoleDeclarationCandidateStatus.WAITING_DEPENDENCY
                    || status == RoleDeclarationCandidateStatus.APPLIED;
        }

        RoleDeclarationQueryPort roleDeclarationQueryPort() {
            return new RoleDeclarationQueryPort() {
                @Override
                public List<WaitingRoleDeclarationView> findWaiting(int limit) {
                    return roleCandidates.values().stream()
                            .filter(candidate -> candidate.status() == RoleDeclarationCandidateStatus.WAITING_DEPENDENCY)
                            .limit(limit)
                            .map(InMemoryRoleStore::toWaitingView)
                            .toList();
                }

                @Override
                public RoleDeclarationStatusView status(String roleCode) {
                    throw new UnsupportedOperationException("Not used in test");
                }
            };
        }

        private static WaitingRoleDeclarationView toWaitingView(RoleDeclarationCandidate candidate) {
            RoleDeclaration declaration = candidate.declaration();
            String eventId = candidate.eventId();
            String contentDigest = candidate.contentDigest();
            Instant receivedAt = candidate.receivedAt();
            return new WaitingRoleDeclarationView(declaration, eventId, contentDigest, receivedAt);
        }

        SecurityManifestRevisionRepository revisionRepository() {
            return new SecurityManifestRevisionRepository() {
                @Override
                public Optional<SecurityManifestCandidate> find(String moduleKey, int revision) {
                    String key = moduleKey + ":" + revision;
                    SecurityManifestCandidate candidate = manifestRevisions.get(key);
                    return Optional.ofNullable(candidate);
                }

                @Override
                public int highestAcceptedRevision(String moduleKey) {
                    return manifestRevisions.values().stream()
                            .filter(candidate -> candidate.manifest().moduleKey().equals(moduleKey))
                            .filter(candidate -> candidate.status() == SecurityManifestCandidateStatus.APPLIED)
                            .mapToInt(candidate -> candidate.manifest().securityRevision())
                            .max()
                            .orElse(0);
                }

                @Override
                public void save(SecurityManifestCandidate candidate) {
                    SecurityManifest manifest = candidate.manifest();
                    String moduleKey = manifest.moduleKey();
                    int securityRevision = manifest.securityRevision();
                    String key = moduleKey + ":" + securityRevision;
                    manifestRevisions.put(key, candidate);
                }
            };
        }

        SecurityManifestInboxRepository inboxRepository() {
            return new SecurityManifestInboxRepository() {
                @Override
                public Optional<SecurityManifestReceipt> find(String eventId) {
                    SecurityManifestReceipt receipt = manifestReceipts.get(eventId);
                    return Optional.ofNullable(receipt);
                }

                @Override
                public void save(SecurityManifestReceipt receipt) {
                    String eventId = receipt.eventId();
                    manifestReceipts.put(eventId, receipt);
                }

                @Override
                public void recordConflict(
                        String eventId,
                        SecurityManifest manifest,
                        String suppliedDigest,
                        String errorCode
                ) {
                    String moduleKey = manifest.moduleKey();
                    int securityRevision = manifest.securityRevision();
                    SecurityManifestReceipt conflict = new SecurityManifestReceipt(
                            eventId,
                            moduleKey,
                            securityRevision,
                            suppliedDigest,
                            SecurityManifestCandidateStatus.QUARANTINED,
                            errorCode
                    );
                    manifestReceipts.put(eventId, conflict);
                }
            };
        }
    }

    private record CandidateKey(String owner, String roleCode, int revision) {
    }
}
