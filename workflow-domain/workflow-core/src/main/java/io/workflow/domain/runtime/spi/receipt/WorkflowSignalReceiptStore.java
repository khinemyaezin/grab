package io.workflow.domain.runtime.spi.receipt;

import java.util.Optional;

public interface WorkflowSignalReceiptStore {

    Optional<WorkflowSignalReceipt> findByMessageId(String messageId);

    void insert(WorkflowSignalReceipt receipt);
}
