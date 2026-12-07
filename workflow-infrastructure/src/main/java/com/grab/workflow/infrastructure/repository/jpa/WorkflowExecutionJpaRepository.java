package com.grab.workflow.infrastructure.repository.jpa;

import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import io.workflow.domain.core.status.ExecutionStatus;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface WorkflowExecutionJpaRepository extends JpaRepository<WorkflowExecutionEntity, String> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select execution from WorkflowExecutionEntity execution where execution.id = :id")
    Optional<WorkflowExecutionEntity> findForTransition(@Param("id") String executionId);

    @Query("""
            select new io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata(
                execution.id, execution.definitionName, execution.definitionVersion, execution.payloadVersion,
                execution.callerScope, execution.status, execution.createdAt, execution.updatedAt,
                execution.resultJson, execution.errorMessage, execution.failureReason)
            from WorkflowExecutionEntity execution
            where execution.id = :id
            """)
    Optional<WorkflowExecutionMetadata> findMetadata(@Param("id") String executionId);

    List<WorkflowExecutionEntity> findByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
            Collection<ExecutionStatus> statuses,
            Instant updatedAt,
            Pageable pageable
    );

    Optional<WorkflowExecutionEntity> findByDefinitionNameAndDefinitionVersionAndCallerScope(
            String definitionName,
            int definitionVersion,
            String callerScope
    );
}
