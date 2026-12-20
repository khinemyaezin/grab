package com.identity.adapter.persistence.repository.jpa;

import com.identity.adapter.persistence.entity.AccessInvitationEntity;
import com.identity.domain.enums.InvitationStatus;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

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

    @Query("""
            select (count(invitation) > 0) from AccessInvitationEntity invitation
            where invitation.role.uuid = :roleUuid
              and invitation.status = com.identity.domain.enums.InvitationStatus.PENDING
            """)
    boolean existsPendingByRoleUuid(@Param("roleUuid") String roleUuid);

    @Modifying
    @Query("""
            update AccessInvitationEntity invitation
            set invitation.role = null
            where invitation.role in (
                select role from RoleEntity role where role.uuid = :roleUuid
            )
              and invitation.status <> com.identity.domain.enums.InvitationStatus.PENDING
            """)
    void detachNonPendingByRoleUuid(@Param("roleUuid") String roleUuid);
}
