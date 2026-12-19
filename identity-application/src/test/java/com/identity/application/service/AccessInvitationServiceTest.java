package com.identity.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.security.core.ScopeDeclaration.Lifecycle;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.read.AccessInvitationView;
import com.identity.application.model.read.ListPendingAccessInvitationsByEmailQuery;
import com.identity.application.model.read.ListPendingAccessInvitationsByScopeQuery;
import com.identity.application.model.write.AcceptAccessInvitationCommand;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.CreateAccessInvitationCommand;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.enums.IdentityManagementMode;
import com.identity.domain.enums.InvitationStatus;
import com.identity.domain.enums.UserStatus;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.application.port.outbound.AccessInvitationQueryPort;
import com.identity.domain.security.CatalogScope;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.service.RoleCatalogDomainService;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import com.identity.domain.valueobject.HashedPassword;
import com.identity.domain.valueobject.ScopeKey;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class AccessInvitationServiceTest {
    private static final String SCOPE_KEY = "merchant.account";
    private static final String SCOPE_ID = "mer-1";

    private SecurityCatalogRepository catalogs;
    private RoleRepository roles;
    private UserRepository users;
    private AccessInvitationRepository invitations;
    private AccessAssignmentRepository assignments;
    private SessionStore sessions;
    private InvitationTokenService tokenService;
    private IdGenerator ids;

    private CreateAccessInvitationService createService;
    private AcceptAccessInvitationService acceptService;

    @BeforeEach
    void setUp() {
        catalogs = Mockito.mock(SecurityCatalogRepository.class);
        roles = Mockito.mock(RoleRepository.class);
        users = Mockito.mock(UserRepository.class);
        invitations = Mockito.mock(AccessInvitationRepository.class);
        assignments = Mockito.mock(AccessAssignmentRepository.class);
        sessions = Mockito.mock(SessionStore.class);
        tokenService = new InvitationTokenService();
        ids = Mockito.mock(IdGenerator.class);

        CatalogScope merchantScope = new CatalogScope(SCOPE_KEY, "merchant", null, Lifecycle.ACTIVE, true, 1);
        SecurityCatalog catalog = SecurityCatalog.rehydrate(
                new CommonId("catalog"), 1, List.of(merchantScope), List.of(), List.of()
        );
        when(catalogs.loadForUpdate()).thenReturn(catalog);

        Authority catalogRead = Authority.create(new CommonId("auth-1"), "CATALOG_READ", "catalog", "Catalog Read", null);
        Role operatorRole = Role.createCustom(
                new CommonId("role-op"), "OPERATOR", "Operator", null, Set.of(catalogRead)
        );
        when(roles.findByCode("OPERATOR")).thenReturn(Optional.of(operatorRole));

        when(ids.generateId()).thenReturn(new CommonId("generated-1"));
        when(invitations.save(any(AccessInvitation.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(assignments.save(any(AccessAssignment.class))).thenAnswer(invocation -> invocation.getArgument(0));

        RoleCatalogDomainService roleCatalogService = new RoleCatalogDomainService();
        AccessInvitationDomainService invitationDomainService = new AccessInvitationDomainService();
        createService = new CreateAccessInvitationService(
                catalogs,
                roles,
                users,
                invitations,
                tokenService,
                ids,
                roleCatalogService,
                invitationDomainService,
                null
        );
        acceptService = new AcceptAccessInvitationService(
                catalogs,
                invitations,
                assignments,
                roles,
                tokenService,
                ids,
                users,
                sessions,
                roleCatalogService,
                invitationDomainService
        );
    }

    @Test
    void create_rejectsDuplicatePendingInvitationForSameEmailAndScope() {
        Id inviterId = new CommonId("usr-owner");
        when(users.findById(inviterId)).thenReturn(Optional.of(user(inviterId, "owner@store.test")));
        when(invitations.existsPending(any(Email.class), any(AccessScope.class), any(Instant.class))).thenReturn(true);

        CreateAccessInvitationCommand command = new CreateAccessInvitationCommand(
                "staff@store.test",
                "OPERATOR",
                SCOPE_KEY,
                SCOPE_ID,
                Instant.now().plusSeconds(3600),
                inviterId,
                SCOPE_KEY,
                SCOPE_ID,
                Set.of("MERCHANT_ADMIN")
        );

        assertThatThrownBy(() -> createService.execute(command))
                .isInstanceOf(IdentityServiceException.class)
                .satisfies(ex -> assertThat(((IdentityServiceException) ex).getMessageSource())
                        .isInstanceOf(IdentityServiceError.AccessInvitationExists.class));
    }

    @Test
    void accept_byInvitationId_createsAssignmentAndMarksAccepted() {
        Id invId = new CommonId("inv-1");
        Id staffId = new CommonId("usr-staff");
        Id ownerId = new CommonId("usr-owner");
        Instant now = Instant.now();
        AccessInvitation pending = new AccessInvitation(
                invId,
                new Email("staff@store.test"),
                "OPERATOR",
                new AccessScope(new ScopeKey(SCOPE_KEY), SCOPE_ID),
                tokenService.hash("raw-token"),
                ownerId,
                InvitationStatus.PENDING,
                now.minusSeconds(60),
                now.plusSeconds(3600),
                null,
                now.minusSeconds(60)
        );
        when(invitations.findById(invId)).thenReturn(Optional.of(pending));
        when(users.findByIdForUpdate(staffId)).thenReturn(Optional.of(user(staffId, "staff@store.test")));
        when(assignments.existsCurrent(staffId, "OPERATOR", pending.getScope())).thenReturn(false);

        AcceptAccessInvitationCommand command = new AcceptAccessInvitationCommand(
                invId, null, SCOPE_KEY, SCOPE_ID, staffId, null
        );
        AccessAssignmentResult result = acceptService.execute(command);

        assertThat(result.roleCode()).isEqualTo("OPERATOR");
        assertThat(result.scopeId()).isEqualTo(SCOPE_ID);
        assertThat(pending.getStatus()).isEqualTo(InvitationStatus.ACCEPTED);
        assertThat(pending.getAcceptedBy()).isEqualTo(staffId);
    }

    @Test
    void accept_withMismatchedExpectedScope_throwsNotFound() {
        Id invId = new CommonId("inv-1");
        Id staffId = new CommonId("usr-staff");
        Instant now = Instant.now();
        AccessInvitation pending = new AccessInvitation(
                invId,
                new Email("staff@store.test"),
                "OPERATOR",
                new AccessScope(new ScopeKey(SCOPE_KEY), "mer-other"),
                tokenService.hash("raw-token"),
                new CommonId("usr-owner"),
                InvitationStatus.PENDING,
                now.minusSeconds(60),
                now.plusSeconds(3600),
                null,
                now.minusSeconds(60)
        );
        when(invitations.findById(invId)).thenReturn(Optional.of(pending));

        AcceptAccessInvitationCommand command = new AcceptAccessInvitationCommand(
                invId, null, SCOPE_KEY, SCOPE_ID, staffId, "staff@store.test"
        );

        assertThatThrownBy(() -> acceptService.execute(command))
                .isInstanceOf(IdentityServiceException.class)
                .satisfies(ex -> assertThat(((IdentityServiceException) ex).getMessageSource())
                        .isInstanceOf(IdentityServiceError.AccessInvitationNotFound.class));
    }

    @Test
    void listPendingQueries_filterAndMapViews() {
        AccessInvitationQueryPort queryPort = Mockito.mock(AccessInvitationQueryPort.class);
        Instant now = Instant.now();
        AccessInvitationView merchantInvite = new AccessInvitationView(
                "inv-1", "staff@store.test", "OPERATOR", SCOPE_KEY, SCOPE_ID,
                "PENDING", "usr-owner", now.plusSeconds(3600), now
        );
        AccessInvitationView platformInvite = new AccessInvitationView(
                "inv-2", "staff@store.test", "SUPPORT", "identity.platform", "platform",
                "PENDING", "usr-admin", now.plusSeconds(3600), now
        );
        when(queryPort.findPendingByInviteeEmail(any(), any())).thenReturn(List.of(merchantInvite, platformInvite));
        when(queryPort.findPendingByScope(any(), any(), any())).thenReturn(List.of(merchantInvite));

        ListPendingAccessInvitationsByEmailService byEmail = new ListPendingAccessInvitationsByEmailService(queryPort);
        List<AccessInvitationResult> merchantOnly = byEmail.execute(
                new ListPendingAccessInvitationsByEmailQuery("STAFF@store.test", SCOPE_KEY)
        );
        assertThat(merchantOnly).hasSize(1);
        assertThat(merchantOnly.getFirst().id()).isEqualTo("inv-1");

        ListPendingAccessInvitationsByScopeService byScope = new ListPendingAccessInvitationsByScopeService(queryPort);
        List<AccessInvitationResult> scopeResults = byScope.execute(
                new ListPendingAccessInvitationsByScopeQuery(SCOPE_KEY, SCOPE_ID)
        );
        assertThat(scopeResults).hasSize(1);
        assertThat(scopeResults.getFirst().invitedBy()).isEqualTo("usr-owner");
    }

    private User user(Id id, String email) {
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
}
