package com.grab.workflow.infrastructure.repository.jpa;

import com.grab.workflow.infrastructure.entity.WorkflowNodeExecutionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface WorkflowNodeExecutionJpaRepository
        extends JpaRepository<WorkflowNodeExecutionEntity, WorkflowNodeExecutionEntity.Pk> {

    List<WorkflowNodeExecutionEntity> findByExecutionIdOrderByNodeIdAsc(String executionId);

    @Modifying
    @Query("delete from WorkflowNodeExecutionEntity node where node.executionId in :executionIds")
    void deleteByExecutionIdIn(@Param("executionIds") Collection<String> executionIds);
}
