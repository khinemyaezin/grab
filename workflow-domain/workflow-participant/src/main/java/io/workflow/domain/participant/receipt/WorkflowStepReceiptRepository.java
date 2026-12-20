package io.workflow.domain.participant.receipt;

import java.util.Optional;

public interface WorkflowStepReceiptRepository {

    Optional<WorkflowStepReceipt> findByLogicalOperationId(String logicalOperationId);

    boolean saveIfAbsent(WorkflowStepReceipt receipt);
}
