package com.grab.workflow.infrastructure.repository.jpa;

import com.grab.workflow.infrastructure.entity.WorkflowSignalReceiptEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;

public interface WorkflowSignalReceiptJpaRepository extends JpaRepository<WorkflowSignalReceiptEntity, String> {

    void deleteByExecutionIdIn(Collection<String> executionIds);
}
