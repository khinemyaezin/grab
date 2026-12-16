package com.identity.adapter.persistence.repository.jpa;

import com.identity.adapter.persistence.entity.AccessInvitationEntity;
import com.identity.domain.enums.InvitationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AccessInvitationJpaRepository extends JpaRepository<AccessInvitationEntity, Long> {
    @EntityGraph(attributePaths = {"role"})
    Optional<AccessInvitationEntity> findByUuid(String uuid);

    @EntityGraph(attributePaths = {"role"})
    Optional<AccessInvitationEntity> findByTokenHash(String tokenHash);

    boolean existsByInviteeEmailAndScopeKeyAndScopeIdAndStatusAndExpiresAtAfter(
            String inviteeEmail,
            String scopeKey,
            String scopeId,
            InvitationStatus status,
            Instant now
    );

    @EntityGraph(attributePaths = {"role"})
    List<AccessInvitationEntity> findByInviteeEmailAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
            String inviteeEmail,
            InvitationStatus status,
            Instant now
    );

    @EntityGraph(attributePaths = {"role"})
    List<AccessInvitationEntity> findByScopeKeyAndScopeIdAndStatusAndExpiresAtAfterOrderByCreatedAtDesc(
            String scopeKey,
            String scopeId,
            InvitationStatus status,
            Instant now
    );
}
