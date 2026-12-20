package com.grab.workflow.infrastructure.repository.jpa;

import com.grab.workflow.infrastructure.entity.WorkflowStartReceiptEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.Optional;

public interface WorkflowStartReceiptJpaRepository
        extends JpaRepository<WorkflowStartReceiptEntity, WorkflowStartReceiptEntity.Pk> {

    Optional<WorkflowStartReceiptEntity> findByCallerScopeAndIdempotencyKey(String callerScope, String idempotencyKey);

    Optional<WorkflowStartReceiptEntity> findByExecutionId(String executionId);

    @Modifying
    @Query("delete from WorkflowStartReceiptEntity receipt where receipt.executionId in :executionIds")
    void deleteByExecutionIdIn(@Param("executionIds") Collection<String> executionIds);
}
