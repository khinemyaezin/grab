package com.grab.workflow.infrastructure.repository.jpa;

import com.grab.workflow.infrastructure.entity.WorkflowSignalReceiptEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;

public interface WorkflowSignalReceiptJpaRepository extends JpaRepository<WorkflowSignalReceiptEntity, String> {

    @Modifying
    @Query("delete from WorkflowSignalReceiptEntity receipt where receipt.executionId in :executionIds")
    void deleteByExecutionIdIn(@Param("executionIds") Collection<String> executionIds);
}
