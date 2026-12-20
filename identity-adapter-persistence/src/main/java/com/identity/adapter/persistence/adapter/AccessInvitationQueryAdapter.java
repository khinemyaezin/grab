package com.identity.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.identity.adapter.persistence.entity.AccessInvitationEntity;
import com.identity.adapter.persistence.repository.jpa.AccessInvitationJpaRepository;
import com.identity.application.model.read.AccessInvitationView;
import com.identity.application.port.outbound.AccessInvitationQueryPort;
import com.identity.domain.enums.InvitationStatus;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.List;

@RequiredArgsConstructor
public class AccessInvitationQueryAdapter implements AccessInvitationQueryPort {
    private final AccessInvitationJpaRepository invitations;
    private final PersistenceExecutor executor;

    @Override
    public List<AccessInvitationView> findPendingByInviteeEmail(String inviteeEmail, Instant now) {
        return executor.query("AccessInvitation", () -> {
            List<AccessInvitationEntity> entities =
                    invitations.findByInviteeEmailAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                            inviteeEmail,
                            InvitationStatus.PENDING,
                            now
                    );
            return entities.stream()
                    .map(this::toView)
                    .toList();
        });
    }

    @Override
    public List<AccessInvitationView> findPendingByScope(String scopeKey, String scopeId, Instant now) {
        return executor.query("AccessInvitation", () -> {
            List<AccessInvitationEntity> entities =
                    invitations.findByScopeKeyAndScopeIdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
                            scopeKey,
                            scopeId,
                            InvitationStatus.PENDING,
                            now
                    );
            return entities.stream()
                    .map(this::toView)
                    .toList();
        });
    }

    private AccessInvitationView toView(AccessInvitationEntity entity) {
        String roleCode = entity.getRole() != null ? entity.getRole().getCode() : entity.getRoleCode();
        return new AccessInvitationView(
                entity.getUuid(),
                entity.getInviteeEmail(),
                roleCode,
                entity.getScopeKey(),
                entity.getScopeId(),
                entity.getStatus().name(),
                entity.getInvitedBy(),
                entity.getExpiresAt(),
                entity.getCreatedAt()
        );
    }
}
