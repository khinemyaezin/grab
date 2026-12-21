package com.identity.adapter.persistence.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.support.PersistenceExecutor;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.valueobject.AccessScope;
import com.identity.adapter.persistence.entity.AccessAssignmentEntity;
import com.identity.adapter.persistence.mapper.jpa.AccessAssignmentJpaAssembler;
import com.identity.adapter.persistence.repository.jpa.AccessAssignmentJpaRepository;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
public class AccessAssignmentRepositoryAdapter implements AccessAssignmentRepository {
    private final AccessAssignmentJpaRepository assignments;
    private final AccessAssignmentJpaAssembler assembler;
    private final DomainEventProducer domainEventProducer;
    private final PersistenceExecutor executor;

    @Override
    public Optional<AccessAssignment> findById(Id id) {
        return executor.query("AccessAssignment", () -> assignments.findByUuid(id.getValue())
                .map(assembler::toDomain));
    }

    @Override
    public Optional<AccessAssignment> findCurrent(
            Id userId,
            String roleCode,
            AccessScope scope
    ) {
        return executor.query("AccessAssignment", () -> assignments.findCurrent(
                userId.getValue(), roleCode, scope.key().value(), scope.scopeId()
        ).map(assembler::toDomain));
    }

    @Override
    public List<AccessAssignment> findEffectiveByUser(Id userId, Instant now) {
        return executor.query("AccessAssignment", () -> assignments
                .findEffectiveByUser(userId.getValue(), now)
                .stream()
                .map(assembler::toDomain)
                .toList());
    }

    @Override
    public List<AccessAssignment> findCurrentByUserAndScope(
            Id userId,
            AccessScope scope
    ) {
        return executor.query("AccessAssignment", () -> assignments
                .findCurrentByUserAndScope(
                        userId.getValue(), scope.key().value(), scope.scopeId()
                )
                .stream()
                .map(assembler::toDomain)
                .toList());
    }

    @Override
    public List<AccessAssignment> findByUser(Id userId) {
        return executor.query("AccessAssignment", () -> assignments
                .findByUser_UuidOrderByCreatedAt(userId.getValue())
                .stream()
                .map(assembler::toDomain)
                .toList());
    }

    @Override
    public boolean existsEffective(
            Id userId,
            String roleCode,
            AccessScope scope,
            Instant now
    ) {
        return executor.query("AccessAssignment", () -> assignments.existsEffective(
                userId.getValue(), roleCode,
                scope.key().value(), scope.scopeId(), now
        ));
    }

    @Override
    public boolean existsCurrent(Id userId, String roleCode, AccessScope scope) {
        return executor.query("AccessAssignment", () -> assignments.existsCurrent(
                userId.getValue(), roleCode, scope.key().value(), scope.scopeId()
        ));
    }

    @Override
    public boolean existsActiveByRoleId(Id roleId) {
        String roleUuid = roleId.getValue();
        return executor.query("AccessAssignment", () -> assignments.existsActiveByRoleUuid(roleUuid));
    }

    @Override
    public List<AccessAssignment> findActiveByScopeAndRole(AccessScope scope, String roleCode) {
        String scopeKey = scope.key().value();
        String scopeId = scope.scopeId();
        return executor.query("AccessAssignment", () -> assignments
                .findActiveByScopeAndRole(scopeKey, scopeId, roleCode)
                .stream()
                .map(assembler::toDomain)
                .toList());
    }

    @Override
    public void detachInactiveByRoleId(Id roleId) {
        String roleUuid = roleId.getValue();
        executor.command("AccessAssignment", () -> {
            assignments.detachInactiveByRoleUuid(roleUuid);
            return null;
        });
    }

    @Override
    public AccessAssignment save(AccessAssignment assignment) {
        return executor.command("AccessAssignment", () -> {
            AccessAssignmentEntity existing = assignments.findByUuid(assignment.getId().getValue()).orElse(null);
            AccessAssignmentEntity saved = assignments.save(assembler.buildFullEntityGraph(assignment, existing));
            List<Event> events = assignment.pullEvents();
            domainEventProducer.produce(
                    assignment.getClass().getSimpleName(),
                    assignment.getId().getValue(),
                    events
            );
            return assembler.toDomain(saved);
        });
    }
}
