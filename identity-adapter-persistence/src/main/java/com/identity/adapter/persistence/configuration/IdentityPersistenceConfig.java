package com.identity.adapter.persistence.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.mapper.IdMapper;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxEventDispatcher;
import com.grab.framework.outbox.OutboxEventSerializer;
import com.grab.framework.outbox.OutboxRelay;
import com.grab.security.core.SecurityManifestPublicationPort;
import com.grab.security.core.SecurityManifestPublicationQueryPort;
import com.grab.framework.support.PersistenceExecutor;
import com.identity.adapter.persistence.adapter.*;
import com.identity.adapter.persistence.entity.IdentitySecurityManifestPublicationEntity;
import com.identity.adapter.persistence.entity.SecurityManifestRevisionEntity;
import com.identity.adapter.persistence.mapper.jpa.AccessAssignmentJpaAssembler;
import com.identity.adapter.persistence.mapper.jpa.AccessInvitationJpaAssembler;
import com.identity.adapter.persistence.mapper.jpa.RoleEntityMapper;
import com.identity.adapter.persistence.mapper.jpa.RoleJpaAssembler;
import com.identity.adapter.persistence.mapper.jpa.RoleMapper;
import com.identity.adapter.persistence.mapper.jpa.SecurityCatalogJpaAssembler;
import com.identity.adapter.persistence.mapper.jpa.UserEntityMapper;
import com.identity.adapter.persistence.mapper.jpa.UserJpaAssembler;
import com.identity.adapter.persistence.mapper.jpa.UserMapper;
import com.identity.adapter.persistence.mapper.jpa.impl.AccessAssignmentJpaAssemblerImpl;
import com.identity.adapter.persistence.mapper.jpa.impl.AccessInvitationJpaAssemblerImpl;
import com.identity.adapter.persistence.mapper.jpa.impl.RoleJpaAssemblerImpl;
import com.identity.adapter.persistence.mapper.jpa.impl.UserJpaAssemblerImpl;
import com.identity.adapter.persistence.repository.jpa.*;
import com.identity.adapter.persistence.security.BcryptPasswordHasher;
import com.identity.adapter.persistence.specification.jpa.SecurityManifestWaitingSpecification;
import com.identity.application.port.outbound.AccessAssignmentQueryPort;
import com.identity.application.port.outbound.AccessInvitationQueryPort;
import com.identity.application.port.outbound.IdentityLookupQueryPort;
import com.identity.application.port.outbound.RoleDeclarationQueryPort;
import com.identity.application.port.outbound.RoleQueryPort;
import com.identity.application.port.outbound.ScopeCatalogQueryPort;
import com.identity.application.port.outbound.ScopeDisplayViewRepository;
import com.identity.application.port.outbound.SecurityManifestQueryPort;
import com.identity.application.port.outbound.UserQueryPort;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.AuthorityRepository;
import com.identity.domain.port.outbound.RoleDeclarationRepository;
import com.identity.domain.port.outbound.RoleDelegationRuleRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.port.outbound.SecurityCatalogRepository;
import com.identity.domain.port.outbound.SecurityManifestInboxRepository;
import com.identity.domain.port.outbound.SecurityManifestRevisionRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.port.outbound.ExternalIdentityRepository;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.service.PasswordHasher;
import com.manifest.adapter.persistence.SecurityManifestEventFactory;
import jakarta.persistence.EntityManager;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.JpaContext;

import java.time.Duration;

@Configuration
@Import(IdentityDomainConfig.class)
public class IdentityPersistenceConfig {

    @Bean("identityPersistenceExecutor")
    public PersistenceExecutor identityPersistenceExecutor() {
        return new IdentityPersistenceExecutor();
    }

    @Bean
    public UserRepository userRepository(
            UserJpaRepository jpaRepository,
            UserJpaAssembler mapper,
            @Qualifier("identityInProcessDomainEventPublisher") DomainEventProducer domainEventProducer,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor) {
        return new UserRepositoryAdapter(jpaRepository, mapper, domainEventProducer, executor);
    }

    @Bean
    public ExternalIdentityRepository externalIdentityRepository(
            ExternalIdentityJpaRepository identities,
            UserJpaRepository users,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor) {
        return new ExternalIdentityRepositoryAdapter(identities, users, executor);
    }

    @Bean
    public RoleRepository roleRepository(
            RoleJpaRepository jpaRepository,
            RoleJpaAssembler mapper,
            @Qualifier("identityInProcessDomainEventPublisher") DomainEventProducer domainEventProducer,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor) {
        return new RoleRepositoryAdapter(jpaRepository, mapper, domainEventProducer, executor);
    }

    @Bean
    public RoleDeclarationRepository roleDeclarationRepository(
            RoleDeclarationRevisionJpaRepository revisions,
            RoleDeclarationInboxJpaRepository inbox,
            RoleDeclarationConflictJpaRepository conflicts,
            RoleDeclarationStateJpaRepository states,
            ObjectMapper objectMapper
    ) {
        return new RoleDeclarationRepositoryAdapter(revisions, inbox, conflicts, states, objectMapper);
    }

    @Bean
    public RoleDeclarationQueryPort roleDeclarationQueryPort(
            RoleDeclarationRevisionJpaRepository revisions,
            RoleDeclarationStateJpaRepository states,
            RoleDeclarationConflictJpaRepository conflicts,
            ObjectMapper objectMapper
    ) {
        return new RoleDeclarationQueryAdapter(revisions, states, conflicts, objectMapper);
    }

    @Bean
    public UserQueryPort userQueryPort(
            UserJpaRepository userJpaRepository,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new UserQueryAdapter(userJpaRepository, executor);
    }

    @Bean
    public RoleQueryPort roleQueryPort(
            RoleJpaRepository jpaRepository,
            AuthorityJpaRepository authorityJpaRepository,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new RoleQueryAdapter(jpaRepository, authorityJpaRepository, executor);
    }

    @Bean
    public AccessAssignmentQueryPort accessAssignmentQueryPort(
            AccessAssignmentJpaRepository assignments,
            ScopeDisplayJpaRepository displays,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new AccessAssignmentQueryAdapter(assignments, displays, executor);
    }

    @Bean
    public ScopeDisplayViewRepository scopeDisplayViewRepository(
            ScopeDisplayJpaRepository displays,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new ScopeDisplayViewRepositoryAdapter(displays, executor);
    }

    @Bean
    public AuthorityRepository authorityRepository(
            AuthorityJpaRepository jpaRepository,
            IdMapper ids,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new AuthorityRepositoryAdapter(jpaRepository, ids, executor);
    }

    @Bean
    public SecurityManifestInboxRepository securityManifestInboxRepository(
            SecurityManifestInboxJpaRepository repository,
            SecurityManifestConflictJpaRepository conflicts,
            ObjectMapper objectMapper
    ) {
        return new SecurityManifestInboxRepositoryAdapter(repository, conflicts, objectMapper);
    }


    @Bean
    public SecurityManifestRevisionRepository securityManifestRevisionRepository(
            SecurityManifestRevisionJpaRepository repository,
            ObjectMapper objectMapper
    ) {
        return new SecurityManifestRevisionRepositoryAdapter(repository, objectMapper);
    }


    @Bean
    public ScopeCatalogQueryPort scopeCatalogQueryPort(ScopeManifestJpaRepository scopes) {
        return new ScopeCatalogQueryAdapter(scopes);
    }

    @Bean
    public SecurityManifestQueryPort securityManifestQueryPort(SecurityManifestRevisionJpaRepository revisions,
                                                               SecurityManifestModuleJpaRepository modules,
                                                               SecurityCatalogStateJpaRepository states,
                                                               SecurityManifestConflictJpaRepository conflicts,
                                                               JpaContext context) {
        EntityManager entityManager = context.getEntityManagerByManagedType(SecurityManifestRevisionEntity.class);
        SecurityManifestWaitingSpecification waiting = new SecurityManifestWaitingSpecification(entityManager);
        return new SecurityManifestQueryAdapter(waiting, revisions, modules, states, conflicts);
    }

    @Bean
    public SecurityCatalogRepository securityCatalogRepository(
            SecurityCatalogStateJpaRepository states,
            SecurityManifestModuleJpaRepository modules,
            ScopeManifestJpaRepository scopes,
            AuthorityJpaRepository authorities,
            IdGenerator ids,
            @Qualifier("identityInProcessDomainEventPublisher") DomainEventProducer outbox,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor) {
        SecurityCatalogJpaAssembler assembler = new SecurityCatalogJpaAssembler(ids);
        return new SecurityCatalogRepositoryAdapter(states, modules, scopes, authorities, assembler, outbox, executor);
    }

    @Bean
    public RoleDelegationRuleRepository roleDelegationRuleRepository(
            RoleDelegationRuleJpaRepository rules,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new RoleDelegationRuleRepositoryAdapter(rules, executor);
    }

    @Bean
    public AccessAssignmentJpaAssembler accessAssignmentJpaAssembler(
            UserJpaRepository users,
            RoleJpaRepository roles,
            IdMapper ids
    ) {
        return new AccessAssignmentJpaAssemblerImpl(users, roles, ids);
    }

    @Bean
    public AccessInvitationJpaAssembler accessInvitationJpaAssembler(
            RoleJpaRepository roles,
            IdMapper ids
    ) {
        return new AccessInvitationJpaAssemblerImpl(roles, ids);
    }

    @Bean
    public AccessAssignmentRepository accessAssignmentRepository(
            AccessAssignmentJpaRepository assignments,
            AccessAssignmentJpaAssembler assembler,
            @Qualifier("identityInProcessDomainEventPublisher") DomainEventProducer domainEventProducer,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new AccessAssignmentRepositoryAdapter(assignments, assembler, domainEventProducer, executor);
    }

    @Bean
    public AccessInvitationRepository accessInvitationRepository(
            AccessInvitationJpaRepository invitations,
            AccessInvitationJpaAssembler assembler,
            @Qualifier("identityInProcessDomainEventPublisher") DomainEventProducer domainEventProducer,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new AccessInvitationRepositoryAdapter(invitations, assembler, domainEventProducer, executor);
    }

    @Bean
    public AccessInvitationQueryPort accessInvitationQueryPort(
            AccessInvitationJpaRepository invitations,
            @Qualifier("identityPersistenceExecutor") PersistenceExecutor executor
    ) {
        return new AccessInvitationQueryAdapter(invitations, executor);
    }

    @Bean
    public SessionStore refreshSessionStore(RefreshSessionJpaRepository sessionRepository, UserJpaRepository userRepository) {
        return new SessionStoreAdapter(sessionRepository, userRepository);
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new BcryptPasswordHasher();
    }

    @Bean
    public UserJpaAssembler userJpaAssembler(UserEntityMapper entityMapper, UserMapper domainMapper) {
        return new UserJpaAssemblerImpl(entityMapper, domainMapper);
    }

    @Bean
    public RoleJpaAssembler roleJpaAssembler(
            RoleEntityMapper entityMapper,
            RoleMapper domainMapper,
            AuthorityJpaRepository authorityRepository) {
        return new RoleJpaAssemblerImpl(entityMapper, domainMapper, authorityRepository);
    }

    @Bean
    public RoleMapper roleMapper(IdMapper ids) {
        return new RoleMapper(ids);
    }

    @Bean
    public IdentityLookupQueryPort identityLookupQueryPort(
            UserJpaRepository users,
            ExternalIdentityJpaRepository externalIdentities,
            AccessAssignmentJpaRepository accessAssignments,
            ScopeCatalogQueryPort scopes) {
        return new IdentityLookupQueryAdapter(
                users, externalIdentities, accessAssignments, scopes
        );
    }

    @Bean("identitySecurityManifestPublicationQueryPort")
    public SecurityManifestPublicationQueryPort identitySecurityManifestPublicationQueryPort(JpaContext context) {
        EntityManager entityManager = context.getEntityManagerByManagedType(IdentitySecurityManifestPublicationEntity.class);
        return new IdentitySecurityManifestPublicationQueryAdapter(entityManager);
    }

    @Bean("identitySecurityManifestPublicationPort")
    public SecurityManifestPublicationPort identitySecurityManifestPublicationPort(
            JpaContext context,
            @Qualifier("identityDomainEventProducer") DomainEventProducer outbox,
            @Qualifier("identitySecurityManifestEventFactory") SecurityManifestEventFactory eventFactory,
            @Value("${security.manifest.republish.fixed-delay-ms:300000}") long intervalMs) {
        return new IdentitySecurityManifestPublicationAdapter(
                context,
                outbox,
                eventFactory,
                Duration.ofMillis(intervalMs)
        );
    }
}
