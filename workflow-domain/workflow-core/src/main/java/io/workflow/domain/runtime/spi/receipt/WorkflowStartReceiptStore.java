package io.workflow.domain.runtime.spi.receipt;

import java.util.Optional;

public interface WorkflowStartReceiptStore {

    Optional<WorkflowStartReceipt> find(String callerScope, String idempotencyKey);

    void insert(WorkflowStartReceipt receipt);
}
