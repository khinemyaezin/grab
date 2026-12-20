package com.identity.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.identity.adapter.persistence.entity.AccessAssignmentEntity;
import com.identity.application.model.read.ScopeDisplayView;
import com.identity.adapter.persistence.repository.jpa.AccessAssignmentJpaRepository;
import com.identity.adapter.persistence.repository.jpa.ScopeDisplayJpaRepository;
import com.identity.application.model.read.AccessAssignmentView;
import com.identity.application.port.outbound.AccessAssignmentQueryPort;
import com.identity.domain.enums.AccessAssignmentStatus;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class AccessAssignmentQueryAdapter implements AccessAssignmentQueryPort {
    private final AccessAssignmentJpaRepository jpaRepository;
    private final ScopeDisplayJpaRepository displays;
    private final PersistenceExecutor executor;

    @Override
    public List<AccessAssignmentView> findByUser(String userId) {
        return executor.query("AccessAssignment", () -> {
            List<AccessAssignmentEntity> entities = jpaRepository.findByUser_UuidOrderByCreatedAt(userId);
            Instant now = Instant.now();
            return mapWithoutDisplay(entities, now);
        });
    }

    @Override
    public List<AccessAssignmentView> findEffectiveByUser(String userId, Instant now) {
        return executor.query("AccessAssignment", () -> {
            List<AccessAssignmentEntity> entities = jpaRepository.findEffectiveByUser(userId, now);
            return enrich(entities, now);
        });
    }

    private List<AccessAssignmentView> mapWithoutDisplay(List<AccessAssignmentEntity> entities, Instant at) {
        if (entities.isEmpty()) {
            return List.of();
        }
        return entities.stream()
                .map(entity -> toView(entity, at, null))
                .toList();
    }

    private List<AccessAssignmentView> enrich(List<AccessAssignmentEntity> entities, Instant at) {
        if (entities.isEmpty()) {
            return List.of();
        }
        List<String> scopeIds = entities.stream().map(AccessAssignmentEntity::getScopeId).distinct().toList();
        List<ScopeDisplayView> displayRows = displays.findDisplays(scopeIds);
        Map<ScopeDisplayKey, ScopeDisplayView> scopeDisplays = displayRows.stream()
                .collect(Collectors.toMap(
                        display -> new ScopeDisplayKey(display.scopeKey(), display.scopeId()),
                        Function.identity(),
                        (first, ignored) -> first
                ));
        return entities.stream().map(entity -> {
            ScopeDisplayKey key = new ScopeDisplayKey(entity.getScopeKey(), entity.getScopeId());
            ScopeDisplayView display = scopeDisplays.get(key);
            return toView(entity, at, display);
        }).toList();
    }

    private AccessAssignmentView toView(AccessAssignmentEntity entity, Instant at, ScopeDisplayView display) {
        AccessAssignmentStatus stored = entity.getStatus();
        AccessAssignmentStatus effective = stored;
        if ((stored == AccessAssignmentStatus.ACTIVE || stored == AccessAssignmentStatus.SUSPENDED)
                && entity.getExpiresAt() != null
                && !entity.getExpiresAt().isAfter(at)) {
            effective = AccessAssignmentStatus.EXPIRED;
        }
        String roleCode = entity.getRole() != null ? entity.getRole().getCode() : entity.getRoleCode();
        return new AccessAssignmentView(
                entity.getUuid(),
                entity.getUser().getUuid(),
                roleCode,
                entity.getScopeKey(),
                entity.getScopeId(),
                stored,
                effective,
                entity.getAssignedBy(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getExpiresAt(),
                display == null ? null : display.title(),
                display == null ? null : display.subtitle()
        );
    }

    private record ScopeDisplayKey(String scopeKey, String scopeId) {
    }
}
