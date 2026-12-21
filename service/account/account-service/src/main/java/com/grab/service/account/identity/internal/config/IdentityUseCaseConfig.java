package com.grab.service.account.identity.internal.config;

import com.grab.framework.id.IdGenerator;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.identity.application.security.PlatformIdentityResolver;
import com.identity.application.port.inbound.AcceptAccessInvitationUseCase;
import com.identity.application.port.inbound.CancelAccessInvitationUseCase;
import com.identity.application.port.inbound.ChangeAccessStatusUseCase;
import com.identity.application.port.inbound.ChangeUserStatusUseCase;
import com.identity.application.port.inbound.CreateAccessInvitationUseCase;
import com.identity.application.port.inbound.CreateRoleUseCase;
import com.identity.application.port.inbound.DeclineAccessInvitationUseCase;
import com.identity.application.port.inbound.FindUserByEmailUseCase;
import com.identity.application.port.inbound.FindUsersByIdsUseCase;
import com.identity.application.port.inbound.EnsureSecurityCatalogStateUseCase;
import com.identity.application.port.inbound.ListAuthoritiesByCodesUseCase;
import com.identity.application.port.inbound.GetRoleDeclarationStatusUseCase;
import com.identity.application.port.inbound.GetSecurityCatalogStatusUseCase;
import com.identity.application.port.inbound.GetUserAccessContextsUseCase;
import com.identity.application.port.inbound.GetExternalUserUseCase;
import com.identity.application.port.inbound.GetUserProfileUseCase;
import com.identity.application.port.inbound.GrantAccessUseCase;
import com.identity.application.port.inbound.IdentityLookupUseCase;
import com.identity.application.port.inbound.ListAccessAssignmentsUseCase;
import com.identity.application.port.inbound.ListAccessContextsUseCase;
import com.identity.application.port.inbound.ListPendingAccessInvitationsByEmailUseCase;
import com.identity.application.port.inbound.ListPendingAccessInvitationsByScopeUseCase;
import com.identity.application.port.inbound.ListRolesByScopeUseCase;
import com.identity.application.port.inbound.ListRolesUseCase;
import com.identity.application.port.inbound.ListUsersUseCase;
import com.identity.application.port.inbound.LinkExternalIdentityUseCase;
import com.identity.application.port.inbound.ListWaitingRoleDeclarationsUseCase;
import com.identity.application.port.inbound.ListWaitingSecurityManifestCandidatesUseCase;
import com.identity.application.port.inbound.LoginUseCase;
import com.identity.application.port.inbound.LogoutUseCase;
import com.identity.application.port.inbound.ProvisionExternalUserUseCase;
import com.identity.application.port.inbound.RefreshTokenUseCase;
import com.identity.application.port.inbound.RegisterRoleDeclarationUseCase;
import com.identity.application.port.inbound.RegisterUseCase;
import com.identity.application.port.inbound.RemoveRoleUseCase;
import com.identity.application.port.inbound.ReplaceAccessUseCase;
import com.identity.application.port.inbound.ResendAccessInvitationUseCase;
import com.identity.application.port.inbound.RevalidateSecurityManifestUseCase;
import com.identity.application.port.inbound.RevokeSessionsByRoleUseCase;
import com.identity.application.port.inbound.RevokeSessionsByScopeUseCase;
import com.identity.application.port.inbound.SearchRolesUseCase;
import com.identity.application.port.inbound.SwitchAccessContextUseCase;
import com.identity.application.port.inbound.UpdateExternalUserUseCase;
import com.identity.application.port.inbound.UpdateRoleUseCase;
import com.identity.application.port.inbound.UpdateScopeDisplayUseCase;
import com.identity.application.port.outbound.AccessAssignmentQueryPort;
import com.identity.application.port.outbound.AccessInvitationQueryPort;
import com.identity.application.port.outbound.EventDeliveryIdPort;
import com.identity.application.port.outbound.IdentityLookupQueryPort;
import com.identity.application.port.outbound.RoleDeclarationQueryPort;
import com.identity.application.port.outbound.RoleQueryPort;
import com.identity.application.port.outbound.ScopeCatalogQueryPort;
import com.identity.application.port.outbound.ScopeDisplayViewRepository;
import com.identity.application.port.outbound.ScopeOwnershipPort;
import com.identity.application.port.outbound.SecurityManifestQueryPort;
import com.identity.application.port.outbound.UserQueryPort;
import com.identity.application.service.AcceptAccessInvitationService;
import com.identity.application.service.CancelAccessInvitationService;
import com.identity.application.service.ChangeAccessStatusService;
import com.identity.application.service.ChangeUserStatusService;
import com.identity.application.service.CreateAccessInvitationService;
import com.identity.application.service.CreateRoleService;
import com.identity.application.service.DeclineAccessInvitationService;
import com.identity.application.service.FindUserByEmailService;
import com.identity.application.service.FindUsersByIdsService;
import com.identity.application.service.EnsureSecurityCatalogStateService;
import com.identity.application.service.ListAuthoritiesByCodesService;
import com.identity.application.service.GetExternalUserService;
import com.identity.application.service.GetRoleDeclarationStatusService;
import com.identity.application.service.GetSecurityCatalogStatusService;
import com.identity.application.service.GetUserAccessContextsService;
import com.identity.application.service.GetUserProfileService;
import com.identity.application.service.GrantAccessService;
import com.identity.application.service.IdentityLookupService;
import com.identity.application.service.ListAccessAssignmentsService;
import com.identity.application.service.ListAccessContextsService;
import com.identity.application.service.ListPendingAccessInvitationsByEmailService;
import com.identity.application.service.ListPendingAccessInvitationsByScopeService;
import com.identity.application.service.ListRolesByScopeService;
import com.identity.application.service.ListRolesService;
import com.identity.application.service.ListUsersService;
import com.identity.application.service.LinkExternalIdentityService;
import com.identity.application.service.ListWaitingRoleDeclarationsService;
import com.identity.application.service.ListWaitingSecurityManifestCandidatesService;
import com.identity.application.service.LoginService;
import com.identity.application.service.LogoutService;
import com.identity.application.service.ProvisionExternalUserService;
import com.identity.application.service.RefreshTokenService;
import com.identity.application.service.RegisterRoleDeclarationService;
import com.identity.application.service.RegisterSecurityManifestService;
import com.identity.application.service.RegisterService;
import com.identity.application.service.RemoveRoleService;
import com.identity.application.service.ReplaceAccessService;
import com.identity.application.service.ResendAccessInvitationService;
import com.identity.application.service.RevalidateSecurityManifestService;
import com.identity.application.service.RevokeSessionsByRoleService;
import com.identity.application.service.RevokeSessionsByScopeService;
import com.identity.application.service.SearchRolesService;
import com.identity.application.service.SwitchAccessContextService;
import com.identity.application.service.UpdateExternalUserService;
import com.identity.application.service.UpdateRoleService;
import com.identity.application.service.UpdateScopeDisplayService;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.AuthorityRepository;
import com.identity.domain.port.outbound.ExternalIdentityRepository;
import com.identity.domain.port.outbound.RoleDeclarationRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SecurityManifestInboxRepository;
import com.identity.domain.port.outbound.SecurityManifestRevisionRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.AccessInvitationDomainService;
import com.identity.domain.service.AccessReplacementDomainService;
import com.identity.domain.service.InvitationTokenService;
import com.identity.domain.service.PasswordHasher;
import com.identity.domain.service.RoleCatalogDomainService;
import com.identity.domain.service.TokenLifeCycle;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;

@Configuration(proxyBeanMethods = false)
public class IdentityUseCaseConfig {

    @Bean
    public InvitationTokenService invitationTokenService() {
        return new InvitationTokenService();
    }

    @Bean
    public RoleCatalogDomainService roleCatalogDomainService() {
        return new RoleCatalogDomainService();
    }

    @Bean
    public AccessInvitationDomainService accessInvitationDomainService() {
        return new AccessInvitationDomainService();
    }

    @Bean
    public AccessReplacementDomainService accessReplacementDomainService() {
        return new AccessReplacementDomainService();
    }

    @Bean
    public EnsureSecurityCatalogStateUseCase ensureSecurityCatalogStateUseCase(
            SecurityCatalogRepository catalogs
    ) {
        return new EnsureSecurityCatalogStateService(catalogs);
    }

    @Bean
    public AcceptAccessInvitationUseCase acceptAccessInvitationUseCase(
            AccessInvitationRepository invitations,
            AccessAssignmentRepository assignments,
            RoleRepository roles,
            InvitationTokenService invitationTokens,
            IdGenerator ids,
            UserRepository users,
            SecurityCatalogRepository catalogs,
            RoleCatalogDomainService roleCatalogService,
            AccessInvitationDomainService invitationDomainService
    ) {
        return new AcceptAccessInvitationService(
                catalogs,
                invitations,
                assignments,
                roles,
                invitationTokens,
                ids,
                users,
                roleCatalogService,
                invitationDomainService
        );
    }

    @Bean
    public DeclineAccessInvitationUseCase declineAccessInvitationUseCase(
            AccessInvitationRepository invitations,
            UserRepository users,
            AccessInvitationDomainService invitationDomainService
    ) {
        return new DeclineAccessInvitationService(invitations, users, invitationDomainService);
    }

    @Bean
    public ResendAccessInvitationUseCase resendAccessInvitationUseCase(
            AccessInvitationRepository invitations,
            SecurityCatalogRepository catalogs,
            InvitationTokenService invitationTokens,
            AccessInvitationDomainService invitationDomainService,
            ScopeOwnershipPort scopeOwnershipPort
    ) {
        return new ResendAccessInvitationService(
                catalogs,
                invitations,
                invitationTokens,
                invitationDomainService,
                scopeOwnershipPort
        );
    }

    @Bean
    public RevokeSessionsByRoleUseCase revokeSessionsByRoleUseCase(
            AccessAssignmentRepository assignments,
            SessionStore sessions
    ) {
        return new RevokeSessionsByRoleService(assignments, sessions);
    }

    @Bean
    public CancelAccessInvitationUseCase cancelAccessInvitationUseCase(
            AccessInvitationRepository invitations,
            SecurityCatalogRepository catalogs,
            AccessInvitationDomainService invitationDomainService,
            ScopeOwnershipPort scopeOwnershipPort
    ) {
        return new CancelAccessInvitationService(catalogs, invitations, invitationDomainService, scopeOwnershipPort);
    }

    @Bean
    public ChangeAccessStatusUseCase changeAccessStatusUseCase(
            AccessAssignmentRepository assignments,
            SessionStore sessions,
            UserRepository users,
            SecurityCatalogRepository catalogs,
            ScopeOwnershipPort scopeOwnershipPort
    ) {
        return new ChangeAccessStatusService(catalogs, assignments, sessions, users, scopeOwnershipPort);
    }

    @Bean
    public ChangeUserStatusUseCase changeUserStatusUseCase(
            UserRepository userRepository,
            SessionStore sessions
    ) {
        return ChangeUserStatusService.forHeadlessAccount(userRepository, sessions);
    }

    @Bean
    public Clock identityClock() {
        return Clock.systemUTC();
    }

    @Bean
    public LinkExternalIdentityUseCase linkExternalIdentityUseCase(
            UserRepository users,
            ExternalIdentityRepository externalIdentities,
            Clock identityClock) {
        return new LinkExternalIdentityService(users, externalIdentities, identityClock);
    }

    @Bean
    public CreateAccessInvitationUseCase createAccessInvitationUseCase(
            RoleRepository roles,
            UserRepository users,
            AccessInvitationRepository invitations,
            InvitationTokenService invitationTokens,
            IdGenerator ids,
            SecurityCatalogRepository catalogs,
            RoleCatalogDomainService roleCatalogService,
            AccessInvitationDomainService invitationDomainService,
            ScopeOwnershipPort scopeOwnershipPort
    ) {
        return new CreateAccessInvitationService(
                catalogs,
                roles,
                users,
                invitations,
                invitationTokens,
                ids,
                roleCatalogService,
                invitationDomainService,
                scopeOwnershipPort
        );
    }

    @Bean
    public ListPendingAccessInvitationsByEmailUseCase listPendingAccessInvitationsByEmailUseCase(
            AccessInvitationQueryPort queryPort
    ) {
        return new ListPendingAccessInvitationsByEmailService(queryPort);
    }

    @Bean
    public ListPendingAccessInvitationsByScopeUseCase listPendingAccessInvitationsByScopeUseCase(
            AccessInvitationQueryPort queryPort
    ) {
        return new ListPendingAccessInvitationsByScopeService(queryPort);
    }

    @Bean
    public CreateRoleUseCase createRoleUseCase(
            RoleRepository roleRepository,
            AuthorityRepository authorityRepository,
            RoleCatalogDomainService roleCatalogService,
            IdGenerator idGenerator
    ) {
        return new CreateRoleService(roleRepository, authorityRepository, roleCatalogService, idGenerator);
    }

    @Bean
    public GetUserProfileUseCase getUserProfileUseCase(UserQueryPort userQueryPort) {
        return new GetUserProfileService(userQueryPort);
    }

    @Bean
    public GrantAccessUseCase grantAccessUseCase(
            UserRepository users,
            RoleRepository roles,
            AccessAssignmentRepository assignments,
            IdGenerator ids,
            ScopeOwnershipPort scopeOwnershipPort,
            SecurityCatalogRepository catalogs,
            SessionStore sessions,
            RoleCatalogDomainService roleCatalogService
    ) {
        return new GrantAccessService(
                users, roles, assignments, ids, scopeOwnershipPort, catalogs, sessions, roleCatalogService
        );
    }

    @Bean
    public ListAccessAssignmentsUseCase listAccessAssignmentsUseCase(AccessAssignmentQueryPort assignments, ScopeCatalogQueryPort scopes) {
        return new ListAccessAssignmentsService(scopes, assignments);
    }

    @Bean
    public ListAccessContextsUseCase listAccessContextsUseCase(
            AccessAssignmentQueryPort assignments,
            ScopeCatalogQueryPort scopes
    ) {
        return new ListAccessContextsService(scopes, assignments);
    }

    @Bean
    public UpdateScopeDisplayUseCase updateScopeDisplayUseCase(ScopeDisplayViewRepository displays) {
        return new UpdateScopeDisplayService(displays);
    }

    @Bean
    public ListRolesUseCase listRolesUseCase(RoleQueryPort roleQueryPort) {
        return new ListRolesService(roleQueryPort);
    }

    @Bean
    public ListUsersUseCase listUsersUseCase(UserQueryPort userQueryPort) {
        return new ListUsersService(userQueryPort);
    }

    @Bean
    public LoginUseCase loginUseCase(
            UserRepository userRepository,
            AccessAssignmentRepository accessAssignments,
            PasswordHasher passwordHasher,
            @Autowired(required = false) TokenLifeCycle tokenLifeCycle,
            @Autowired(required = false) PlatformIdentityResolver identityResolver
    ) {
        return new LoginService(userRepository, accessAssignments, passwordHasher, tokenLifeCycle, identityResolver);
    }

    @Bean
    public LogoutUseCase logoutUseCase(@Autowired(required = false) TokenLifeCycle tokenLifeCycle) {
        return new LogoutService(tokenLifeCycle);
    }

    @Bean
    public UpdateRoleUseCase updateRoleUseCase(
            RoleRepository roleRepository,
            AuthorityRepository authorityRepository,
            RoleCatalogDomainService roleCatalogService
    ) {
        return new UpdateRoleService(roleRepository, authorityRepository, roleCatalogService);
    }

    @Bean
    public RemoveRoleUseCase removeRoleUseCase(
            RoleRepository roleRepository,
            AccessAssignmentRepository accessAssignmentRepository,
            AccessInvitationRepository accessInvitationRepository,
            RoleCatalogDomainService roleCatalogService
    ) {
        return new RemoveRoleService(
                roleRepository,
                accessAssignmentRepository,
                accessInvitationRepository,
                roleCatalogService
        );
    }

    @Bean
    public EventDeliveryIdPort identityEventDeliveryIdPort() {
        return () -> OutboxDeliveryContext.currentEventId().orElseThrow(() ->
                new IllegalStateException("Missing outbox delivery context for identity registration"));
    }

    @Bean
    public RegisterSecurityManifestService registerSecurityManifestUseCase(
            SecurityCatalogRepository catalogs, SecurityManifestRevisionRepository revisions,
            SecurityManifestInboxRepository inbox, EventDeliveryIdPort deliveryIds) {
        return new RegisterSecurityManifestService(catalogs, revisions, inbox, deliveryIds);
    }

    @Bean
    public GetSecurityCatalogStatusUseCase getSecurityCatalogStatusUseCase(SecurityManifestQueryPort manifests) {
        return new GetSecurityCatalogStatusService(manifests);
    }

    @Bean
    public ListWaitingSecurityManifestCandidatesUseCase listWaitingSecurityManifestCandidatesUseCase(
            SecurityManifestQueryPort manifests) {
        return new ListWaitingSecurityManifestCandidatesService(manifests);
    }

    @Bean
    public RevalidateSecurityManifestUseCase revalidateSecurityManifestUseCase(
            SecurityManifestRevisionRepository revisions, RegisterSecurityManifestService registration,
            SecurityCatalogRepository catalogs) {
        return new RevalidateSecurityManifestService(catalogs, revisions, registration);
    }

    @Bean
    public RefreshTokenUseCase refreshTokenUseCase(@Autowired(required = false) TokenLifeCycle tokenLifeCycle) {
        return new RefreshTokenService(tokenLifeCycle);
    }

    @Bean
    public RegisterUseCase registerUseCase(
            UserRepository users,
            PasswordHasher passwordHasher,
            IdGenerator idGenerator
    ) {
        return new RegisterService(users, passwordHasher, idGenerator);
    }

    @Bean
    public ReplaceAccessUseCase replaceAccessUseCase(
            UserRepository users,
            RoleRepository roles,
            AccessAssignmentRepository assignments,
            SessionStore sessions,
            IdGenerator ids,
            SecurityCatalogRepository catalogs,
            RoleCatalogDomainService roleCatalogService,
            AccessReplacementDomainService accessReplacementService
    ) {
        return new ReplaceAccessService(
                users, roles, assignments, sessions, ids, catalogs, roleCatalogService, accessReplacementService
        );
    }

    @Bean
    public SearchRolesUseCase searchRolesUseCase(RoleQueryPort roleQueryPort) {
        return new SearchRolesService(roleQueryPort);
    }

    @Bean
    public SwitchAccessContextUseCase switchAccessContextUseCase(
            UserRepository users,
            AccessAssignmentRepository assignments,
            @Autowired(required = false) PlatformIdentityResolver identityResolver,
            @Autowired(required = false) TokenLifeCycle tokenLifeCycle
    ) {
        return new SwitchAccessContextService(users, assignments, identityResolver, tokenLifeCycle);
    }

    @Bean
    public IdentityLookupUseCase identityLookupUseCase(IdentityLookupQueryPort identityLookupQueryPort) {
        return new IdentityLookupService(identityLookupQueryPort);
    }

    @Bean
    public RevokeSessionsByScopeUseCase revokeSessionsByScopeUseCase(SessionStore sessionStore) {
        return new RevokeSessionsByScopeService(sessionStore);
    }

    @Bean
    public RegisterRoleDeclarationUseCase registerRoleDeclarationUseCase(
            SecurityCatalogRepository catalogs,
            RoleRepository roles,
            AuthorityRepository authorities,
            RoleDeclarationRepository declarations,
            IdGenerator ids,
            EventDeliveryIdPort deliveryIds
    ) {
        return new RegisterRoleDeclarationService(catalogs, roles, authorities, declarations, ids, deliveryIds);
    }

    @Bean
    public ListWaitingRoleDeclarationsUseCase listWaitingRoleDeclarationsUseCase(
            RoleDeclarationQueryPort declarations
    ) {
        return new ListWaitingRoleDeclarationsService(declarations);
    }

    @Bean
    public GetRoleDeclarationStatusUseCase getRoleDeclarationStatusUseCase(
            RoleDeclarationQueryPort declarations
    ) {
        return new GetRoleDeclarationStatusService(declarations);
    }

    @Bean
    public ProvisionExternalUserUseCase provisionExternalUserUseCase(
            UserRepository users,
            ExternalIdentityRepository externalIdentities,
            IdGenerator idGenerator
    ) {
        return new ProvisionExternalUserService(users, externalIdentities, idGenerator);
    }

    @Bean
    public UpdateExternalUserUseCase updateExternalUserUseCase(
            UserRepository users,
            ExternalIdentityRepository externalIdentities,
            IdGenerator idGenerator
    ) {
        return new UpdateExternalUserService(users, externalIdentities, idGenerator);
    }

    @Bean
    public GetUserAccessContextsUseCase getUserAccessContextsUseCase(
            ScopeCatalogQueryPort scopes,
            AccessAssignmentQueryPort assignments,
            RoleQueryPort roles
    ) {
        return new GetUserAccessContextsService(scopes, assignments, roles);
    }

    @Bean
    public GetExternalUserUseCase getExternalUserUseCase(
            UserRepository users,
            ExternalIdentityRepository externalIdentities,
            IdGenerator idGenerator
    ) {
        return new GetExternalUserService(users, externalIdentities, idGenerator);
    }

    @Bean
    public FindUserByEmailUseCase findUserByEmailUseCase(UserQueryPort userQueryPort) {
        return new FindUserByEmailService(userQueryPort);
    }

    @Bean
    public FindUsersByIdsUseCase findUsersByIdsUseCase(UserQueryPort userQueryPort) {
        return new FindUsersByIdsService(userQueryPort);
    }

    @Bean
    public ListRolesByScopeUseCase listRolesByScopeUseCase(RoleQueryPort roleQueryPort) {
        return new ListRolesByScopeService(roleQueryPort);
    }

    @Bean
    public ListAuthoritiesByCodesUseCase listAuthoritiesByCodesUseCase(RoleQueryPort roleQueryPort) {
        return new ListAuthoritiesByCodesService(roleQueryPort);
    }
}

