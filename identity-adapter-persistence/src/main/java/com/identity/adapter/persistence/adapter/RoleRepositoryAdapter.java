package com.identity.adapter.persistence.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.support.PersistenceExecutor;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.mapper.jpa.RoleJpaAssembler;
import com.identity.adapter.persistence.repository.jpa.RoleJpaRepository;
import com.identity.domain.aggregate.Role;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.valueobject.AccessScope;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class RoleRepositoryAdapter implements RoleRepository {

    private static final Logger log = Loggers.getLogger(RoleRepositoryAdapter.class);

    private final RoleJpaRepository jpaRepository;
    private final RoleJpaAssembler mapper;
    private final DomainEventProducer domainEventProducer;
    private final PersistenceExecutor executor;

    @Override
    public Optional<Role> findByUuid(Id id) {
        if (id == null) {
            return Optional.empty();
        }
        String uuid = id.getValue();
        log.debug("Loading role by uuid={}", uuid);
        return executor.query("Role", () -> jpaRepository.findByUuid(uuid).map(mapper::toFullDomainGraph));
    }

    @Override
    public Optional<Role> findByCode(String code) {
        log.debug("Loading role by code={}", code);
        return executor.query("Role", () -> {
            Optional<RoleEntity> found = findGlobalEntity(code);
            return found.map(mapper::toFullDomainGraph);
        });
    }

    @Override
    public Optional<Role> findByCodeAndScope(String code, AccessScope scope) {
        log.debug("Loading role by code={}, scope={}", code, scope);
        return executor.query("Role", () -> {
            Optional<RoleEntity> found = findEntityByCodeAndScope(code, scope);
            return found.map(mapper::toFullDomainGraph);
        });
    }

    @Override
    public Set<Role> findByCodes(Set<String> codes) {
        log.debug("Loading roles by codes={}", codes);
        if (codes == null || codes.isEmpty()) {
            return Set.of();
        }
        return executor.query("Role", () -> {
            List<RoleEntity> entities = jpaRepository.findByCodeInAndScopeKeyIsNull(codes);
            return entities.stream()
                    .map(mapper::toFullDomainGraph)
                    .collect(Collectors.toSet());
        });
    }

    @Override
    public Role save(Role role) {
        return executor.command("Role", () -> {
            String roleId = role.getId().getValue();
            String roleCode = role.getCode();
            AccessScope scope = role.getScope();
            log.info("Persisting role id={}, code={}, scope={}", roleId, roleCode, scope);
            Optional<RoleEntity> byUuid = jpaRepository.findByUuid(roleId);
            Optional<RoleEntity> existingEntity = byUuid.isPresent()
                    ? byUuid
                    : findEntityByCodeAndScope(roleCode, scope);
            RoleEntity entity = mapper.buildFullEntityGraph(role, existingEntity.orElse(null));
            RoleEntity saved = jpaRepository.save(entity);

            List<Event> events = role.pullEvents();
            String aggregateType = role.getClass().getSimpleName();
            domainEventProducer.produce(aggregateType, roleId, events);
            log.info("Persisted role id={}, code={}, publishedEvents={}", roleId, roleCode, events.size());

            return mapper.toFullDomainGraph(saved);
        });
    }

    @Override
    public void delete(Role role) {
        executor.command("Role", () -> {
            String roleId = role.getId().getValue();
            String roleCode = role.getCode();
            AccessScope scope = role.getScope();
            log.info("Deleting role id={}, code={}, scope={}", roleId, roleCode, scope);
            Optional<RoleEntity> byUuid = jpaRepository.findByUuid(roleId);
            Optional<RoleEntity> found = byUuid.isPresent()
                    ? byUuid
                    : findEntityByCodeAndScope(roleCode, scope);
            if (found.isEmpty()) {
                return null;
            }
            RoleEntity entity = found.get();
            entity.getAuthorities().clear();
            jpaRepository.delete(entity);
            return null;
        });
    }

    private Optional<RoleEntity> findGlobalEntity(String code) {
        return jpaRepository.findByCodeAndScopeKeyIsNull(code);
    }

    private Optional<RoleEntity> findEntityByCodeAndScope(String code, AccessScope scope) {
        if (scope == null) {
            return findGlobalEntity(code);
        }
        String scopeKey = scope.key().value();
        String scopeId = scope.scopeId();
        return jpaRepository.findByCodeAndScopeKeyAndScopeId(code, scopeKey, scopeId);
    }
}
