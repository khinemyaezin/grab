package com.grab.service.account.merchant.internal;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.command.impl.DefaultCommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.cqrs.query.impl.DefaultQueryBus;
import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.security.core.ScopeDeclaration.Lifecycle;
import com.grab.service.account.identity.internal.adapter.outbound.event.IdentityAccessInvitationEventPublisher;
import com.grab.service.account.identity.internal.command.handler.AcceptAccessInvitationCommandHandler;
import com.grab.service.account.identity.internal.command.handler.CancelAccessInvitationCommandHandler;
import com.grab.service.account.identity.internal.command.handler.CreateAccessInvitationCommandHandler;
import com.grab.service.account.identity.internal.command.handler.ReplaceAccessCommandHandler;
import com.grab.service.account.identity.internal.query.handler.ListPendingAccessInvitationsByEmailQueryHandler;
import com.grab.service.account.identity.internal.query.handler.ListPendingAccessInvitationsByScopeQueryHandler;
import com.grab.service.account.merchant.internal.adapter.inbound.event.MerchantAccessInvitationListener;
import com.grab.service.contract.event.account.identity.AccessInvitationAcceptedIntegrationEvent;
import com.grab.service.account.merchant.internal.adapter.inbound.event.MerchantMemberAccessSyncListener;
import com.grab.service.account.merchant.internal.adapter.outbound.IdentityAccessInvitationAdapter;
import com.grab.service.account.merchant.internal.adapter.outbound.IdentityAccessManagementAdapter;
import com.grab.service.account.merchant.internal.command.handler.ActivateMerchantMemberFromInvitationCommandHandler;
import com.grab.service.account.merchant.internal.command.handler.ChangeMerchantMemberRoleCommandHandler;
import com.grab.service.account.merchant.internal.command.handler.InviteMerchantMemberCommandHandler;
import com.grab.service.account.merchant.internal.command.handler.RemoveMerchantMemberCommandHandler;
import com.grab.service.account.merchant.internal.command.handler.SyncMerchantMemberRoleAccessCommandHandler;
import com.identity.application.model.read.AccessInvitationView;
import com.identity.application.model.write.AcceptAccessInvitationCommand;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.port.outbound.AccessInvitationQueryPort;
import com.identity.application.service.AcceptAccessInvitationService;
import com.identity.application.service.CancelAccessInvitationService;
import com.identity.application.service.CreateAccessInvitationService;
import com.identity.application.service.ListPendingAccessInvitationsByEmailService;
import com.identity.application.service.ListPendingAccessInvitationsByScopeService;
import com.identity.application.service.ReplaceAccessService;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.enums.IdentityManagementMode;
import com.identity.domain.enums.InvitationStatus;
import com.identity.domain.enums.UserStatus;
import com.identity.domain.event.AccessInvitationChangedEvent;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.AuthorityRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.security.CatalogScope;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.service.AccessReplacementDomainService;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.service.RoleCatalogDomainService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import com.identity.domain.valueobject.HashedPassword;
import com.merchant.application.exception.MerchantServiceException;
import com.merchant.application.model.read.ListMerchantMembersQuery;
import com.merchant.application.model.read.ListMyPendingInvitationsQuery;
import com.merchant.application.model.read.MerchantAccountView;
import com.merchant.application.model.read.MerchantInvitationView;
import com.merchant.application.model.read.MerchantMemberView;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.ChangeMerchantMemberRoleCommand;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantInvitationResult;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.model.write.RemoveMerchantMemberCommand;
import com.merchant.application.port.outbound.MerchantAccountQueryPort;
import com.merchant.application.port.outbound.MerchantMemberQueryPort;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort;
import com.merchant.application.port.outbound.MerchantUserDirectoryPort;
import com.merchant.application.security.MerchantScopeManifest;
import com.merchant.application.service.AcceptMerchantMemberInvitationService;
import com.merchant.application.service.ActivateMerchantMemberFromInvitationService;
import com.merchant.application.service.ChangeMerchantMemberRoleService;
import com.merchant.application.service.InviteMerchantMemberService;
import com.merchant.application.service.ListMerchantMembersService;
import com.merchant.application.service.ListMyPendingInvitationsService;
import com.merchant.application.service.RemoveMerchantMemberService;
import com.merchant.application.service.SyncMerchantMemberRoleAccessService;
import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.aggregate.MerchantMember;
import com.merchant.domain.enums.MemberStatus;
import com.merchant.domain.enums.MerchantStatus;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.event.MerchantMemberRoleChangedEvent;
import com.merchant.domain.port.outbound.MerchantAccountRepository;
import com.merchant.domain.port.outbound.MerchantMemberRepository;
import com.merchant.domain.service.MerchantTeamGovernanceService;
import com.merchant.domain.valueobject.BusinessRegistration;
import com.merchant.domain.valueobject.ContactInformation;
import com.merchant.domain.valueobject.MerchantName;
import com.merchant.domain.valueobject.MerchantRole;
import com.merchant.domain.valueobject.RegisteredAddress;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class MerchantAccessInvitationFlowTest {
    private static final String MERCHANT_SCOPE = MerchantScopeManifest.ACCOUNT_SCOPE_KEY;

    private final Instant now = Instant.now();
    private final Id merchantId = new CommonId("mer-1");
    private final Id ownerId = new CommonId("usr-owner");
    private final Id staffId = new CommonId("usr-staff");
    private final Id newcomerId = new CommonId("usr-newcomer");

    private InMemoryIdentityStore identityStore;
    private InMemoryMerchantStore merchantStore;
    private CommandBus commandBus;
    private QueryBus queryBus;
    private InviteMerchantMemberService inviteService;
    private AcceptMerchantMemberInvitationService acceptService;
    private RemoveMerchantMemberService removeService;
    private ListMerchantMembersService listMembersService;
    private ListMyPendingInvitationsService listMyInvitationsService;
    private ChangeMerchantMemberRoleService changeRoleService;
    private AtomicReference<String> lastGeneratedToken;

    @BeforeEach
    void setUp() {
        AtomicInteger idSeq = new AtomicInteger(1);
        IdGenerator idGenerator = new IdGenerator() {
            @Override
            public Id generateId() {
                return new CommonId("id-" + idSeq.getAndIncrement());
            }

            @Override
            public Id convertIdFrom(String rawId) {
                return new CommonId(rawId);
            }
        };

        lastGeneratedToken = new AtomicReference<>();
        InvitationTokenService tokenService = new InvitationTokenService() {
            @Override
            public String generate() {
                String token = super.generate();
                lastGeneratedToken.set(token);
                return token;
            }
        };

        identityStore = new InMemoryIdentityStore();
        merchantStore = new InMemoryMerchantStore();

        Authority inviteWrite = Authority.create(new CommonId("auth-inv"), "ACCESS_INVITATION_WRITE", "identity", "Invite", null);
        Authority catalogRead = Authority.create(new CommonId("auth-cat"), "CATALOG_READ", "catalog", "Catalog Read", null);
        Authority inventoryRead = Authority.create(new CommonId("auth-inv-r"), "INVENTORY_READ", "inventory", "Inventory Read", null);
        identityStore.authorities.put(inviteWrite.getCode(), inviteWrite);
        identityStore.authorities.put(catalogRead.getCode(), catalogRead);
        identityStore.authorities.put(inventoryRead.getCode(), inventoryRead);

        Role adminRole = Role.createCustom(
                new CommonId("role-admin"), "MERCHANT_ADMIN", "Merchant Admin", null,
                Set.of(inviteWrite, catalogRead, inventoryRead)
        );
        Role operatorRole = Role.createCustom(
                new CommonId("role-op"), "OPERATOR", "Operator", null,
                AccessScope.from(MERCHANT_SCOPE, merchantId.getValue()),
                Set.of(catalogRead)
        );
        Role supervisorRole = Role.createCustom(
                new CommonId("role-sup"), "SUPERVISOR", "Supervisor", null,
                AccessScope.from(MERCHANT_SCOPE, merchantId.getValue()),
                Set.of(catalogRead, inventoryRead)
        );
        Role merchantCashierRole = Role.createCustom(
                new CommonId("role-cashier"), "CASHIER", "Cashier", null,
                AccessScope.from(MERCHANT_SCOPE, merchantId.getValue()),
                Set.of(catalogRead)
        );
        Role otherMerchantRole = Role.createCustom(
                new CommonId("role-other"), "OTHER_MERCHANT_ROLE", "Other Merchant Role", null,
                AccessScope.from(MERCHANT_SCOPE, "mer-other"),
                Set.of(catalogRead)
        );
        identityStore.putRole(adminRole);
        identityStore.putRole(operatorRole);
        identityStore.putRole(supervisorRole);
        identityStore.putRole(merchantCashierRole);
        identityStore.putRole(otherMerchantRole);

        identityStore.users.put(ownerId.getValue(), newUser(ownerId, "owner@store.test"));
        identityStore.users.put(staffId.getValue(), newUser(staffId, "staff@store.test"));

        MerchantAccount merchant = activeMerchant();
        merchantStore.merchants.put(merchantId.getValue(), merchant);
        MerchantMember ownerMember = MerchantMember.createAdmin(new CommonId("mem-owner"), merchantId, ownerId, now);
        ownerMember.pullEvents();
        merchantStore.members.put(ownerMember.getId().getValue(), ownerMember);

        SessionStore sessionStore = mock(SessionStore.class);

        RoleCatalogDomainService roleCatalogService = new RoleCatalogDomainService();
        AccessInvitationDomainService invitationDomainService = new AccessInvitationDomainService();
        AccessReplacementDomainService replacementDomainService = new AccessReplacementDomainService();
        MerchantTeamGovernanceService teamGovernance = new MerchantTeamGovernanceService();

        CreateAccessInvitationService createInv = new CreateAccessInvitationService(
                identityStore.catalogRepo(),
                identityStore.roleRepo(),
                identityStore.userRepo(),
                identityStore.invitationRepo(),
                tokenService,
                idGenerator,
                roleCatalogService,
                invitationDomainService,
                null
        );
        AcceptAccessInvitationService acceptInv = new AcceptAccessInvitationService(
                identityStore.catalogRepo(),
                identityStore.invitationRepo(),
                identityStore.assignmentRepo(),
                identityStore.roleRepo(),
                tokenService,
                idGenerator,
                identityStore.userRepo(),
                roleCatalogService,
                invitationDomainService
        );
        CancelAccessInvitationService cancelInv = new CancelAccessInvitationService(
                identityStore.catalogRepo(),
                identityStore.invitationRepo(),
                invitationDomainService,
                null
        );
        ReplaceAccessService replaceAccess = new ReplaceAccessService(
                identityStore.userRepo(),
                identityStore.roleRepo(),
                identityStore.assignmentRepo(),
                sessionStore,
                idGenerator,
                identityStore.catalogRepo(),
                roleCatalogService,
                replacementDomainService
        );
        ListPendingAccessInvitationsByEmailService listByEmail =
                new ListPendingAccessInvitationsByEmailService(identityStore.invitationQueryPort());
        ListPendingAccessInvitationsByScopeService listByScope =
                new ListPendingAccessInvitationsByScopeService(identityStore.invitationQueryPort());

        ActivateMerchantMemberFromInvitationService activateService =
                new ActivateMerchantMemberFromInvitationService(merchantStore.memberRepo(), idGenerator);

        DefaultCommandBus mutableCommandBus = new DefaultCommandBus(List.of());
        DefaultQueryBus mutableQueryBus = new DefaultQueryBus(List.of());
        this.commandBus = mutableCommandBus;
        this.queryBus = mutableQueryBus;

        IdentityAccessInvitationAdapter invitationAdapter =
                new IdentityAccessInvitationAdapter(commandBus, queryBus, idGenerator);
        IdentityAccessManagementAdapter accessAdapter =
                new IdentityAccessManagementAdapter(commandBus, idGenerator);

        MerchantUserDirectoryPort userDirectory = identityStore.userDirectoryPort();
        MerchantRoleDirectoryPort roleDirectory = identityStore.roleDirectoryPort();

        inviteService = new InviteMerchantMemberService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                idGenerator,
                userDirectory,
                invitationAdapter,
                teamGovernance
        );
        acceptService = new AcceptMerchantMemberInvitationService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                invitationAdapter,
                idGenerator,
                userDirectory
        );
        removeService = new RemoveMerchantMemberService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                teamGovernance,
                invitationAdapter
        );
        listMembersService = new ListMerchantMembersService(
                merchantStore.memberQueryPort(),
                userDirectory,
                invitationAdapter
        );
        listMyInvitationsService = new ListMyPendingInvitationsService(
                merchantStore.merchantQueryPort(),
                userDirectory,
                invitationAdapter
        );
        changeRoleService = new ChangeMerchantMemberRoleService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                teamGovernance,
                roleDirectory,
                userDirectory
        );
        SyncMerchantMemberRoleAccessService syncRoleService = new SyncMerchantMemberRoleAccessService(accessAdapter);

        this.commandBus = new DefaultCommandBus(List.of(
                new CreateAccessInvitationCommandHandler(createInv),
                new AcceptAccessInvitationCommandHandler(acceptInv),
                new CancelAccessInvitationCommandHandler(cancelInv),
                new ReplaceAccessCommandHandler(replaceAccess),
                new InviteMerchantMemberCommandHandler(inviteService),
                new ActivateMerchantMemberFromInvitationCommandHandler(activateService),
                new RemoveMerchantMemberCommandHandler(removeService),
                new ChangeMerchantMemberRoleCommandHandler(changeRoleService),
                new SyncMerchantMemberRoleAccessCommandHandler(syncRoleService)
        ));
        this.queryBus = new DefaultQueryBus(List.of(
                new ListPendingAccessInvitationsByEmailQueryHandler(listByEmail),
                new ListPendingAccessInvitationsByScopeQueryHandler(listByScope)
        ));

        IdentityAccessInvitationAdapter wiredInvitationAdapter =
                new IdentityAccessInvitationAdapter(this.commandBus, this.queryBus, idGenerator);
        IdentityAccessManagementAdapter wiredAccessAdapter =
                new IdentityAccessManagementAdapter(this.commandBus, idGenerator);
        inviteService = new InviteMerchantMemberService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                idGenerator,
                userDirectory,
                wiredInvitationAdapter,
                teamGovernance
        );
        acceptService = new AcceptMerchantMemberInvitationService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                wiredInvitationAdapter,
                idGenerator,
                userDirectory
        );
        removeService = new RemoveMerchantMemberService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                teamGovernance,
                wiredInvitationAdapter
        );
        listMembersService = new ListMerchantMembersService(
                merchantStore.memberQueryPort(),
                userDirectory,
                wiredInvitationAdapter
        );
        listMyInvitationsService = new ListMyPendingInvitationsService(
                merchantStore.merchantQueryPort(),
                userDirectory,
                wiredInvitationAdapter
        );
        SyncMerchantMemberRoleAccessService wiredSyncRole = new SyncMerchantMemberRoleAccessService(wiredAccessAdapter);

        this.commandBus = new DefaultCommandBus(List.of(
                new CreateAccessInvitationCommandHandler(createInv),
                new AcceptAccessInvitationCommandHandler(acceptInv),
                new CancelAccessInvitationCommandHandler(cancelInv),
                new ReplaceAccessCommandHandler(replaceAccess),
                new InviteMerchantMemberCommandHandler(inviteService),
                new ActivateMerchantMemberFromInvitationCommandHandler(activateService),
                new RemoveMerchantMemberCommandHandler(removeService),
                new ChangeMerchantMemberRoleCommandHandler(changeRoleService),
                new SyncMerchantMemberRoleAccessCommandHandler(wiredSyncRole)
        ));

        PlatformTransactionManager noopTxManager = new PlatformTransactionManager() {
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
        Set<String> processedEventKeys = new HashSet<>();
        ProcessedEventRepository inMemoryProcessedEvents = new ProcessedEventRepository() {
            @Override
            public boolean markProcessed(String consumer, UUID eventId) {
                return processedEventKeys.add(consumer + "::" + eventId);
            }

            @Override
            public int deleteProcessedBefore(Instant cutoff, int limit) {
                return 0;
            }
        };
        MerchantAccessInvitationListener invitationListener = new MerchantAccessInvitationListener(
                this.commandBus, idGenerator, noopTxManager, inMemoryProcessedEvents);
        DomainEventProducer outboxRelayProducer = (aggregateType, aggregateId, events) -> {
            if (events == null) {
                return;
            }
            for (Event produced : events) {
                if (produced instanceof AccessInvitationAcceptedIntegrationEvent accepted) {
                    OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                            UUID.randomUUID(),
                            AccessInvitationAcceptedIntegrationEvent.class.getName(),
                            aggregateType,
                            aggregateId,
                            1,
                            Instant.now(),
                            "{}",
                            "{\"contentType\":\"application/json\"}"
                    );
                    OutboxDeliveryContext.run(metadata, () -> invitationListener.onAccessInvitationAccepted(accepted));
                }
            }
        };
        IdentityAccessInvitationEventPublisher invitationEventPublisher =
                new IdentityAccessInvitationEventPublisher(outboxRelayProducer);
        MerchantMemberAccessSyncListener memberSyncListener =
                new MerchantMemberAccessSyncListener(this.commandBus, idGenerator);

        identityStore.onEvent = event -> {
            if (event instanceof AccessInvitationChangedEvent changed) {
                invitationEventPublisher.onAccessInvitationChanged(changed);
            }
        };
        merchantStore.onEvent = event -> {
            if (event instanceof MerchantMemberRoleChangedEvent roleChanged) {
                memberSyncListener.onMemberRoleChanged(roleChanged);
            }
        };

        wiredInvitationAdapter = new IdentityAccessInvitationAdapter(this.commandBus, this.queryBus, idGenerator);
        inviteService = new InviteMerchantMemberService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                idGenerator,
                userDirectory,
                wiredInvitationAdapter,
                teamGovernance
        );
        acceptService = new AcceptMerchantMemberInvitationService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                wiredInvitationAdapter,
                idGenerator,
                userDirectory
        );
        removeService = new RemoveMerchantMemberService(
                merchantStore.merchantRepo(),
                merchantStore.memberRepo(),
                teamGovernance,
                wiredInvitationAdapter
        );
        listMembersService = new ListMerchantMembersService(
                merchantStore.memberQueryPort(),
                userDirectory,
                wiredInvitationAdapter
        );
        listMyInvitationsService = new ListMyPendingInvitationsService(
                merchantStore.merchantQueryPort(),
                userDirectory,
                wiredInvitationAdapter
        );
    }

    @Test
    void unregisteredEmailInvite_thenRegisterAndAcceptByToken_createsAssignmentAndActivatesMerchantMember() {
        MerchantMemberResult invited = inviteService.execute(new InviteMerchantMemberCommand(
                merchantId, ownerId, null, "newcomer@store.test", MerchantRole.of("OPERATOR"),
                now.plusSeconds(3600), Set.of("MERCHANT_ADMIN"), MERCHANT_SCOPE, merchantId.getValue()
        ));

        assertThat(invited.status()).isEqualTo("INVITED");
        assertThat(invited.userId()).isNull();
        assertThat(invited.email()).isEqualTo("newcomer@store.test");
        assertThat(merchantStore.members.values()).hasSize(1);
        assertThat(identityStore.invitations.values()).hasSize(1);

        List<MerchantMemberResult> rosterBeforeAccept = listMembersService.execute(new ListMerchantMembersQuery(merchantId));
        assertThat(rosterBeforeAccept).hasSize(2);
        assertThat(rosterBeforeAccept).anySatisfy(row -> {
            assertThat(row.email()).isEqualTo("newcomer@store.test");
            assertThat(row.status()).isEqualTo("INVITED");
        });

        identityStore.users.put(newcomerId.getValue(), newUser(newcomerId, "newcomer@store.test"));

        List<MerchantInvitationResult> myInvites = listMyInvitationsService.execute(
                new ListMyPendingInvitationsQuery(newcomerId, "newcomer@store.test")
        );
        assertThat(myInvites).hasSize(1);
        assertThat(myInvites.getFirst().merchantDisplayName()).isEqualTo("Test Merchant");
        assertThat(myInvites.getFirst().memberId()).isEqualTo(invited.memberId());

        String rawToken = lastGeneratedToken.get();
        AccessAssignmentResult assignment = commandBus.dispatch(
                new AcceptAccessInvitationCommand(null, rawToken, null, null, newcomerId, "newcomer@store.test")
        );

        assertThat(assignment.roleCode()).isEqualTo("OPERATOR");
        assertThat(assignment.scopeKey()).isEqualTo(MERCHANT_SCOPE);
        assertThat(assignment.scopeId()).isEqualTo(merchantId.getValue());
        assertThat(merchantStore.members.values()).hasSize(2);
        MerchantMember activated = merchantStore.memberRepo()
                .findByMerchantIdAndUserId(merchantId, newcomerId)
                .orElseThrow();
        assertThat(activated.isActive()).isTrue();
        assertThat(activated.getRole().name()).isEqualTo("OPERATOR");
        assertThat(listMyInvitationsService.execute(
                new ListMyPendingInvitationsQuery(newcomerId, "newcomer@store.test")
        )).isEmpty();
    }

    @Test
    void registeredUserInvite_acceptInApp_thenChangeRoleSyncsIdentityWithoutAuthoritiesSnapshot() {
        MerchantMemberResult invited = inviteService.execute(new InviteMerchantMemberCommand(
                merchantId, ownerId, null, "staff@store.test", MerchantRole.of("OPERATOR"),
                now.plusSeconds(3600), Set.of("MERCHANT_ADMIN"), MERCHANT_SCOPE, merchantId.getValue()
        ));

        MerchantMemberResult accepted = acceptService.execute(new AcceptMerchantMemberInvitationCommand(
                merchantId, new CommonId(invited.memberId()), null, staffId, "staff@store.test"
        ));

        assertThat(accepted.status()).isEqualTo("ACTIVE");
        assertThat(accepted.role()).isEqualTo("OPERATOR");
        assertThat(identityStore.assignments.values()).hasSize(1);

        MerchantMemberResult updated = changeRoleService.execute(new ChangeMerchantMemberRoleCommand(
                merchantId, new CommonId(accepted.memberId()), ownerId, MerchantRole.of("SUPERVISOR")
        ));

        assertThat(updated.role()).isEqualTo("SUPERVISOR");
        List<AccessAssignment> current = identityStore.assignmentRepo()
                .findCurrentByUserAndScope(staffId, AccessScope.from(MERCHANT_SCOPE, merchantId.getValue()));
        assertThat(current).hasSize(1);
        assertThat(current.getFirst().getRoleCode()).isEqualTo("SUPERVISOR");
    }

    @Test
    void cancelPendingInvitationViaRemoveMember_preventsAcceptanceAndLeavesNoMerchantMember() {
        MerchantMemberResult invited = inviteService.execute(new InviteMerchantMemberCommand(
                merchantId, ownerId, null, "staff@store.test", MerchantRole.of("OPERATOR"),
                now.plusSeconds(3600), Set.of("MERCHANT_ADMIN"), MERCHANT_SCOPE, merchantId.getValue()
        ));

        MerchantMemberResult removed = removeService.execute(new RemoveMerchantMemberCommand(
                merchantId, new CommonId(invited.memberId()), ownerId, Set.of("MERCHANT_ADMIN")
        ));

        assertThat(removed.status()).isEqualTo("CANCELLED");
        AccessInvitation stored = identityStore.invitations.get(invited.memberId());
        assertThat(stored.getStatus()).isEqualTo(InvitationStatus.CANCELLED);

        assertThatThrownBy(() -> acceptService.execute(new AcceptMerchantMemberInvitationCommand(
                merchantId, new CommonId(invited.memberId()), null, staffId, "staff@store.test"
        ))).isInstanceOf(IdentityDomainValidationException.class);
        assertThat(merchantStore.memberRepo().findByMerchantIdAndUserId(merchantId, staffId)).isEmpty();
    }

    @Test
    void scopedCustomRoleInvite_succeedsForOwningMerchantAndRejectsOtherMerchantRole() {
        MerchantMemberResult invited = inviteService.execute(new InviteMerchantMemberCommand(
                merchantId,
                ownerId,
                null,
                "cashier@store.test",
                MerchantRole.of("CASHIER"),
                now.plusSeconds(3600),
                Set.of("MERCHANT_ADMIN"),
                MERCHANT_SCOPE,
                merchantId.getValue()
        ));

        assertThat(invited.status()).isEqualTo("INVITED");
        assertThat(invited.role()).isEqualTo("CASHIER");
        assertThat(invited.email()).isEqualTo("cashier@store.test");

        assertThatThrownBy(() -> inviteService.execute(new InviteMerchantMemberCommand(
                merchantId,
                ownerId,
                null,
                "other@store.test",
                MerchantRole.of("OTHER_MERCHANT_ROLE"),
                now.plusSeconds(3600),
                Set.of("MERCHANT_ADMIN"),
                MERCHANT_SCOPE,
                merchantId.getValue()
        ))).isInstanceOf(com.identity.application.exception.IdentityServiceException.class);
    }

    private MerchantAccount activeMerchant() {
        MerchantAccount merchant = MerchantAccount.startDraft(
                merchantId, ownerId, MerchantType.THIRD_PARTY, "SG", "Test Merchant", now
        );
        merchant.updateProfile(
                new MerchantName("Legal Name", "Test Merchant"),
                new BusinessRegistration("SG", "REG-001"),
                new ContactInformation("owner@store.test", "+6590001111"),
                new RegisteredAddress("1 Main Road", null, "Singapore", "SG", "018989", "SG"),
                now
        );
        merchant.submit(ownerId, now);
        merchant.approve(new CommonId("reviewer"), now);
        merchant.pullEvents();
        return merchant;
    }

    private User newUser(Id id, String email) {
        return new User(
                id,
                new Email(email),
                new HashedPassword("$2a$10$validhashvalueforuser"),
                IdentityManagementMode.LOCAL,
                UserStatus.ACTIVE,
                LocalDateTime.now(),
                LocalDateTime.now()
        );
    }

    private static final class InMemoryIdentityStore {
        final Map<String, Authority> authorities = new HashMap<>();
        final List<Role> roles = new ArrayList<>();
        final Map<String, User> users = new HashMap<>();
        final Map<String, AccessInvitation> invitations = new HashMap<>();
        final Map<String, AccessAssignment> assignments = new HashMap<>();
        java.util.function.Consumer<Event> onEvent = ignored -> {};

        void putRole(Role role) {
            roles.removeIf(existing -> existing.getCode().equals(role.getCode())
                    && existing.belongsTo(role.getScope()));
            roles.add(role);
        }

        SecurityCatalogRepository catalogRepo() {
            CatalogScope scope = new CatalogScope(MERCHANT_SCOPE, "merchant", null, Lifecycle.ACTIVE, true, 1);
            SecurityCatalog catalog = SecurityCatalog.rehydrate(
                    new CommonId("catalog"), 1, List.of(scope), List.of(), List.of()
            );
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
                public void save(SecurityCatalog value) {
                }
            };
        }

        AuthorityRepository authorityRepo() {
            return new AuthorityRepository() {
                @Override
                public Set<Authority> findActiveByCodes(Set<String> codes) {
                    return codes.stream()
                            .map(authorities::get)
                            .filter(a -> a != null && a.isActive())
                            .collect(Collectors.toSet());
                }

                @Override
                public void upsertAll(List<Authority> list) {
                    for (Authority authority : list) {
                        authorities.put(authority.getCode(), authority);
                    }
                }
            };
        }

        RoleRepository roleRepo() {
            return new RoleRepository() {
                @Override
                public Optional<Role> findByUuid(Id id) {
                    return roles.stream().filter(r -> r.getId().equals(id)).findFirst();
                }

                @Override
                public Optional<Role> findByCode(String code) {
                    return roles.stream()
                            .filter(r -> r.getCode().equals(code) && !r.isScoped())
                            .findFirst();
                }

                @Override
                public Optional<Role> findByCodeAndScope(String code, AccessScope scope) {
                    if (scope == null) {
                        return findByCode(code);
                    }
                    return roles.stream()
                            .filter(r -> r.getCode().equals(code) && r.belongsTo(scope))
                            .findFirst();
                }

                @Override
                public Set<Role> findByCodes(Set<String> codes) {
                    return roles.stream()
                            .filter(r -> codes.contains(r.getCode()) && !r.isScoped())
                            .collect(Collectors.toSet());
                }

                @Override
                public Role save(Role role) {
                    putRole(role);
                    return role;
                }

                @Override
                public void delete(Role role) {
                    roles.removeIf(r -> r.getId().equals(role.getId()));
                }
            };
        }

        UserRepository userRepo() {
            return new UserRepository() {
                @Override
                public Optional<User> findById(Id id) {
                    return Optional.ofNullable(users.get(id.getValue()));
                }

                @Override
                public Optional<User> findByIdForUpdate(Id id) {
                    return findById(id);
                }

                @Override
                public Optional<User> findByEmail(Email email) {
                    return users.values().stream()
                            .filter(u -> u.getEmail().equals(email))
                            .findFirst();
                }

                @Override
                public User save(User user) {
                    users.put(user.getId().getValue(), user);
                    return user;
                }

                @Override
                public boolean existsByEmail(Email email) {
                    return findByEmail(email).isPresent();
                }
            };
        }

        AccessInvitationRepository invitationRepo() {
            return new AccessInvitationRepository() {
                @Override
                public Optional<AccessInvitation> findById(Id id) {
                    return Optional.ofNullable(invitations.get(id.getValue()));
                }

                @Override
                public Optional<AccessInvitation> findByTokenHash(String tokenHash) {
                    return invitations.values().stream()
                            .filter(inv -> inv.getTokenHash().equals(tokenHash))
                            .findFirst();
                }

                @Override
                public boolean existsPending(Email inviteeEmail, AccessScope scope, Instant now) {
                    return invitations.values().stream()
                            .anyMatch(inv -> inv.getInviteeEmail().equals(inviteeEmail)
                                    && inv.getScope().equals(scope)
                                    && inv.isPendingAt(now));
                }

                @Override
                public AccessInvitation save(AccessInvitation invitation) {
                    invitations.put(invitation.getId().getValue(), invitation);
                    List<Event> events = new ArrayList<>(invitation.pullEvents());
                    for (Event event : events) {
                        onEvent.accept(event);
                    }
                    return invitation;
                }
            };
        }

        AccessInvitationQueryPort invitationQueryPort() {
            return new AccessInvitationQueryPort() {
                @Override
                public List<AccessInvitationView> findPendingByInviteeEmail(String inviteeEmail, Instant now) {
                    return invitations.values().stream()
                            .filter(inv -> inv.getInviteeEmail().value().equalsIgnoreCase(inviteeEmail))
                            .filter(inv -> inv.isPendingAt(now))
                            .map(this::toView)
                            .toList();
                }

                @Override
                public List<AccessInvitationView> findPendingByScope(String scopeKey, String scopeId, Instant now) {
                    return invitations.values().stream()
                            .filter(inv -> inv.getScope().key().value().equalsIgnoreCase(scopeKey))
                            .filter(inv -> inv.getScope().scopeId().equals(scopeId))
                            .filter(inv -> inv.isPendingAt(now))
                            .map(this::toView)
                            .toList();
                }

                private AccessInvitationView toView(AccessInvitation inv) {
                    return new AccessInvitationView(
                            inv.getId().getValue(),
                            inv.getInviteeEmail().value(),
                            inv.getRoleCode(),
                            inv.getScope().key().value(),
                            inv.getScope().scopeId(),
                            inv.getStatus().name(),
                            inv.getInvitedBy().getValue(),
                            inv.getExpiresAt(),
                            inv.getCreatedAt()
                    );
                }
            };
        }

        AccessAssignmentRepository assignmentRepo() {
            return new AccessAssignmentRepository() {
                @Override
                public Optional<AccessAssignment> findById(Id id) {
                    return Optional.ofNullable(assignments.get(id.getValue()));
                }

                @Override
                public Optional<AccessAssignment> findCurrent(Id userId, String roleCode, AccessScope scope) {
                    return findCurrentByUserAndScope(userId, scope).stream()
                            .filter(a -> a.getRoleCode().equalsIgnoreCase(roleCode))
                            .findFirst();
                }

                @Override
                public List<AccessAssignment> findEffectiveByUser(Id userId, Instant at) {
                    return assignments.values().stream()
                            .filter(a -> a.getUserId().equals(userId) && a.isEffectiveAt(at))
                            .toList();
                }

                @Override
                public List<AccessAssignment> findCurrentByUserAndScope(Id userId, AccessScope scope) {
                    return assignments.values().stream()
                            .filter(a -> a.getUserId().equals(userId))
                            .filter(a -> a.getScope().equals(scope))
                            .filter(a -> a.getStatus().name().equals("ACTIVE") || a.getStatus().name().equals("SUSPENDED"))
                            .toList();
                }

                @Override
                public List<AccessAssignment> findByUser(Id userId) {
                    return assignments.values().stream()
                            .filter(a -> a.getUserId().equals(userId))
                            .toList();
                }

                @Override
                public boolean existsEffective(Id userId, String roleCode, AccessScope scope, Instant at) {
                    return findCurrentByUserAndScope(userId, scope).stream()
                            .anyMatch(a -> a.getRoleCode().equalsIgnoreCase(roleCode) && a.isEffectiveAt(at));
                }

                @Override
                public boolean existsCurrent(Id userId, String roleCode, AccessScope scope) {
                    return findCurrentByUserAndScope(userId, scope).stream()
                            .anyMatch(a -> a.getRoleCode().equalsIgnoreCase(roleCode));
                }

                @Override
                public AccessAssignment save(AccessAssignment assignment) {
                    assignments.put(assignment.getId().getValue(), assignment);
                    assignment.pullEvents();
                    return assignment;
                }
            };
        }

        MerchantUserDirectoryPort userDirectoryPort() {
            return new MerchantUserDirectoryPort() {
                @Override
                public Optional<UserDirectoryEntry> findByEmail(String email) {
                    return users.values().stream()
                            .filter(u -> u.getEmail().value().equalsIgnoreCase(email))
                            .findFirst()
                            .map(u -> new UserDirectoryEntry(u.getId().getValue(), u.getEmail().value()));
                }

                @Override
                public Map<String, UserDirectoryEntry> findByUserIds(Set<String> userIds) {
                    Map<String, UserDirectoryEntry> result = new HashMap<>();
                    for (String id : userIds) {
                        User user = users.get(id);
                        if (user != null) {
                            result.put(id, new UserDirectoryEntry(id, user.getEmail().value()));
                        }
                    }
                    return result;
                }
            };
        }

        MerchantRoleDirectoryPort roleDirectoryPort() {
            return (scopeKey, scopeId) -> {
                AccessScope scope = (scopeKey != null && !scopeKey.isBlank() && scopeId != null && !scopeId.isBlank())
                        ? AccessScope.from(scopeKey, scopeId)
                        : null;
                return roles.stream()
                        .filter(r -> !r.isScoped() || (scope != null && r.belongsTo(scope)))
                        .map(r -> new MerchantRoleDirectoryPort.RoleDirectoryEntry(
                                r.getCode(),
                                r.getKind().name(),
                                r.isActive(),
                                r.isAssignable(),
                                r.getScope() == null ? null : r.getScope().key().value(),
                                r.getScope() == null ? null : r.getScope().scopeId()
                        ))
                        .toList();
            };
        }
    }

    private static final class InMemoryMerchantStore {
        final Map<String, MerchantAccount> merchants = new HashMap<>();
        final Map<String, MerchantMember> members = new HashMap<>();
        java.util.function.Consumer<Event> onEvent = ignored -> {};

        MerchantAccountRepository merchantRepo() {
            return new MerchantAccountRepository() {
                @Override
                public Optional<MerchantAccount> findById(Id id) {
                    return Optional.ofNullable(merchants.get(id.getValue()));
                }

                @Override
                public List<MerchantAccount> findByApplicantUserId(Id applicantUserId) {
                    return List.of();
                }

                @Override
                public List<MerchantAccount> findByStatus(MerchantStatus status) {
                    return List.of();
                }

                @Override
                public boolean existsOpenApplication(Id applicantUserId, MerchantType type) {
                    return false;
                }

                @Override
                public boolean existsRegistration(BusinessRegistration registration, Id excludingId) {
                    return false;
                }

                @Override
                public MerchantAccount save(MerchantAccount merchant) {
                    merchants.put(merchant.getId().getValue(), merchant);
                    return merchant;
                }
            };
        }

        MerchantAccountQueryPort merchantQueryPort() {
            return new MerchantAccountQueryPort() {
                @Override
                public Optional<MerchantAccountView> findById(String merchantId) {
                    return Optional.ofNullable(merchants.get(merchantId)).map(this::toView);
                }

                @Override
                public List<MerchantAccountView> findByIds(Set<String> merchantIds) {
                    return merchantIds.stream()
                            .map(merchants::get)
                            .filter(m -> m != null)
                            .map(this::toView)
                            .toList();
                }

                @Override
                public List<MerchantAccountView> findByApplicantUserId(String applicantUserId) {
                    return List.of();
                }

                @Override
                public List<MerchantAccountView> findByStatus(MerchantStatus status) {
                    return List.of();
                }

                @Override
                public Optional<MerchantAccountView> findByApplicantUserIdAndType(String applicantUserId, MerchantType type) {
                    return Optional.empty();
                }

                private MerchantAccountView toView(MerchantAccount account) {
                    return new MerchantAccountView(
                            account.getId().getValue(),
                            account.getApplicantUserId().getValue(),
                            account.getType(),
                            account.getPrimaryMarketCountryCode(),
                            account.getName().legalName(),
                            account.getName().displayName(),
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            null,
                            account.getStatus(),
                            null,
                            null,
                            null,
                            account.getCreatedAt(),
                            account.getUpdatedAt(),
                            account.getVersion()
                    );
                }
            };
        }

        MerchantMemberRepository memberRepo() {
            return new MerchantMemberRepository() {
                @Override
                public Optional<MerchantMember> findById(Id id) {
                    return Optional.ofNullable(members.get(id.getValue()));
                }

                @Override
                public Optional<MerchantMember> findByMerchantIdAndUserId(Id merchantId, Id userId) {
                    return members.values().stream()
                            .filter(m -> m.getMerchantId().equals(merchantId) && m.getUserId().equals(userId))
                            .findFirst();
                }

                @Override
                public boolean existsByMerchantIdAndUserId(Id merchantId, Id userId) {
                    return findByMerchantIdAndUserId(merchantId, userId).isPresent();
                }

                @Override
                public boolean existsActiveOrInvitedByMerchantIdAndUserId(Id merchantId, Id userId) {
                    return findByMerchantIdAndUserId(merchantId, userId)
                            .map(m -> m.isActive() || m.isInvited())
                            .orElse(false);
                }

                @Override
                public long countActiveAdmins(Id merchantId) {
                    return members.values().stream()
                            .filter(m -> m.getMerchantId().equals(merchantId) && m.isActive() && m.isAdmin())
                            .count();
                }

                @Override
                public MerchantMember save(MerchantMember member) {
                    members.put(member.getId().getValue(), member);
                    List<Event> events = new ArrayList<>(member.pullEvents());
                    for (Event event : events) {
                        onEvent.accept(event);
                    }
                    return member;
                }
            };
        }

        MerchantMemberQueryPort memberQueryPort() {
            return new MerchantMemberQueryPort() {
                @Override
                public List<MerchantMemberView> findByMerchantId(String merchantId) {
                    return members.values().stream()
                            .filter(m -> m.getMerchantId().getValue().equals(merchantId))
                            .map(this::toView)
                            .toList();
                }

                @Override
                public Optional<MerchantMemberView> findById(String memberId) {
                    return Optional.ofNullable(members.get(memberId)).map(this::toView);
                }

                @Override
                public Optional<MerchantMemberView> findByMerchantIdAndUserId(String merchantId, String userId) {
                    return members.values().stream()
                            .filter(m -> m.getMerchantId().getValue().equals(merchantId)
                                    && m.getUserId().getValue().equals(userId))
                            .findFirst()
                            .map(this::toView);
                }

                private MerchantMemberView toView(MerchantMember m) {
                    return new MerchantMemberView(
                            m.getId().getValue(),
                            m.getMerchantId().getValue(),
                            m.getUserId().getValue(),
                            null,
                            m.getRole().name(),
                            m.getStatus().name(),
                            m.getInvitedBy() == null ? null : m.getInvitedBy().getValue(),
                            m.getInvitationExpiresAt(),
                            m.getJoinedAt(),
                            m.getCreatedAt(),
                            m.getUpdatedAt(),
                            m.getVersion(),
                            m.getAccessProvisioningStatus() == null ? null : m.getAccessProvisioningStatus().name(),
                            m.getAccessProvisioningError()
                    );
                }
            };
        }
    }
}
