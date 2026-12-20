package com.grab.workflow.infrastructure.repository.jpa;

import com.grab.workflow.infrastructure.entity.WorkflowTimerEntity;
import com.grab.workflow.infrastructure.entity.WorkflowTimerStatus;
import io.workflow.domain.core.status.WorkflowPhase;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WorkflowTimerJpaRepository extends JpaRepository<WorkflowTimerEntity, Long> {

    String SKIP_LOCKED = "-2";

    boolean existsByExecutionIdAndNodeIdAndNodeGenerationAndPurposeAndPhase(
            String executionId,
            String nodeId,
            long nodeGeneration,
            String purpose,
            WorkflowPhase phase
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = SKIP_LOCKED))
    List<WorkflowTimerEntity> findByStatusAndDueAtLessThanEqualOrderByDueAtAsc(
            WorkflowTimerStatus status,
            Instant dueAt,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = SKIP_LOCKED))
    List<WorkflowTimerEntity> findByStatusAndLeaseExpiresAtLessThanEqualOrderByDueAtAsc(
            WorkflowTimerStatus status,
            Instant leaseExpiresAt,
            Pageable pageable
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select timer from WorkflowTimerEntity timer where timer.id = :id")
    Optional<WorkflowTimerEntity> findByIdForUpdate(@Param("id") Long id);

    @Modifying
    @Query("delete from WorkflowTimerEntity timer where timer.executionId in :executionIds")
    void deleteByExecutionIdIn(@Param("executionIds") Collection<String> executionIds);
}
