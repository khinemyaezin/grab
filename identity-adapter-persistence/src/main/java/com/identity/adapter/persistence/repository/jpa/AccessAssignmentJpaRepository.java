package com.identity.adapter.persistence.repository.jpa;

import com.identity.adapter.persistence.entity.AccessAssignmentEntity;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AccessAssignmentJpaRepository extends JpaRepository<AccessAssignmentEntity, Long> {
    @EntityGraph(attributePaths = {"user", "role", "role.authorities"})
    Optional<AccessAssignmentEntity> findByUuid(String uuid);

    @EntityGraph(attributePaths = {"user", "role", "role.authorities"})
    Optional<AccessAssignmentEntity> findByUuidAndUser_Uuid(String uuid, String userId);

    @EntityGraph(attributePaths = {"user", "role", "role.authorities"})
    @Query("""
            select assignment from AccessAssignmentEntity assignment
            where assignment.user.uuid = :userId
              and assignment.role.active = true
              and assignment.status = com.identity.domain.enums.AccessAssignmentStatus.ACTIVE
              and (assignment.expiresAt is null or assignment.expiresAt > :now)
            order by assignment.createdAt
            """)
    List<AccessAssignmentEntity> findEffectiveByUser(
            @Param("userId") String userId,
            @Param("now") Instant now
    );

    @Query("""
            select assignment from AccessAssignmentEntity assignment
            where assignment.uuid = :assignmentId
              and assignment.user.uuid = :userId
            """)
    Optional<AccessAssignmentEntity> findForContext(
            @Param("assignmentId") String assignmentId,
            @Param("userId") String userId
    );

    @EntityGraph(attributePaths = {"user", "role"})
    @Query("""
            select assignment from AccessAssignmentEntity assignment
            where assignment.user.uuid = :userId
              and assignment.role.code = :roleCode
              and assignment.scopeKey = :scopeKey
              and assignment.scopeId = :scopeId
              and assignment.status in (
                  com.identity.domain.enums.AccessAssignmentStatus.ACTIVE,
                  com.identity.domain.enums.AccessAssignmentStatus.SUSPENDED
              )
            """)
    Optional<AccessAssignmentEntity> findCurrent(
            @Param("userId") String userId,
            @Param("roleCode") String roleCode,
            @Param("scopeKey") String scopeKey,
            @Param("scopeId") String scopeId
    );

    @EntityGraph(attributePaths = {"user", "role"})
    @Query("""
            select assignment from AccessAssignmentEntity assignment
            where assignment.user.uuid = :userId
              and assignment.scopeKey = :scopeKey
              and assignment.scopeId = :scopeId
              and assignment.status in (
                  com.identity.domain.enums.AccessAssignmentStatus.ACTIVE,
                  com.identity.domain.enums.AccessAssignmentStatus.SUSPENDED
              )
            """)
    List<AccessAssignmentEntity> findCurrentByUserAndScope(
            @Param("userId") String userId,
            @Param("scopeKey") String scopeKey,
            @Param("scopeId") String scopeId
    );

    @Query("""
            select (count(assignment) > 0) from AccessAssignmentEntity assignment
            where assignment.user.uuid = :userId
              and assignment.role.code = :roleCode
              and assignment.scopeKey = :scopeKey
              and assignment.scopeId = :scopeId
              and assignment.status = com.identity.domain.enums.AccessAssignmentStatus.ACTIVE
              and assignment.role.active = true
              and (assignment.expiresAt is null or assignment.expiresAt > :now)
            """)
    boolean existsEffective(
            @Param("userId") String userId,
            @Param("roleCode") String roleCode,
            @Param("scopeKey") String scopeKey,
            @Param("scopeId") String scopeId,
            @Param("now") Instant now
    );

    @Query("""
            select (count(assignment) > 0) from AccessAssignmentEntity assignment
            where assignment.user.uuid = :userId
              and assignment.role.code = :roleCode
              and assignment.scopeKey = :scopeKey
              and assignment.scopeId = :scopeId
              and assignment.status in (
                  com.identity.domain.enums.AccessAssignmentStatus.ACTIVE,
                  com.identity.domain.enums.AccessAssignmentStatus.SUSPENDED
              )
            """)
    boolean existsCurrent(
            @Param("userId") String userId,
            @Param("roleCode") String roleCode,
            @Param("scopeKey") String scopeKey,
            @Param("scopeId") String scopeId
    );

    @EntityGraph(attributePaths = {"user", "role"})
    List<AccessAssignmentEntity> findByUser_UuidOrderByCreatedAt(String userId);

    @Query("""
            select (count(assignment) > 0) from AccessAssignmentEntity assignment
            where assignment.role.uuid = :roleUuid
              and assignment.status = com.identity.domain.enums.AccessAssignmentStatus.ACTIVE
            """)
    boolean existsActiveByRoleUuid(@Param("roleUuid") String roleUuid);

    @EntityGraph(attributePaths = {"user", "role"})
    @Query("""
            select assignment from AccessAssignmentEntity assignment
            where assignment.scopeKey = :scopeKey
              and assignment.scopeId = :scopeId
              and assignment.role.code = :roleCode
              and assignment.status = com.identity.domain.enums.AccessAssignmentStatus.ACTIVE
            """)
    List<AccessAssignmentEntity> findActiveByScopeAndRole(
            @Param("scopeKey") String scopeKey,
            @Param("scopeId") String scopeId,
            @Param("roleCode") String roleCode
    );

    @Modifying
    @Query("""
            update AccessAssignmentEntity assignment
            set assignment.role = null
            where assignment.role in (
                select role from RoleEntity role where role.uuid = :roleUuid
            )
              and assignment.status <> com.identity.domain.enums.AccessAssignmentStatus.ACTIVE
            """)
    void detachInactiveByRoleUuid(@Param("roleUuid") String roleUuid);
}

