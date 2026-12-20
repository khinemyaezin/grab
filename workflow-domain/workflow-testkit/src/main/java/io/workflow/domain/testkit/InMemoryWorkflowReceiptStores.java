package io.workflow.domain.testkit;

import io.workflow.domain.core.exception.WorkflowReceiptConflictException;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceipt;
import io.workflow.domain.runtime.spi.receipt.WorkflowSignalReceiptStore;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceipt;
import io.workflow.domain.runtime.spi.receipt.WorkflowStartReceiptStore;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

public final class InMemoryWorkflowReceiptStores implements WorkflowStartReceiptStore, WorkflowSignalReceiptStore {

    private final Map<String, WorkflowStartReceipt> startReceipts = new LinkedHashMap<>();
    private final Map<String, WorkflowSignalReceipt> signalReceiptsByMessage = new LinkedHashMap<>();

    @Override
    public Optional<WorkflowStartReceipt> find(String callerScope, String idempotencyKey) {
        return Optional.ofNullable(startReceipts.get(callerScope + "|" + idempotencyKey));
    }

    @Override
    public void insert(WorkflowStartReceipt receipt) {
        String key = receipt.callerScope() + "|" + receipt.idempotencyKey();
        if (startReceipts.putIfAbsent(key, receipt) != null) {
            throw new WorkflowReceiptConflictException("Duplicate start receipt: " + key, null);
        }
    }

    @Override
    public Optional<WorkflowSignalReceipt> findByMessageId(String messageId) {
        return Optional.ofNullable(signalReceiptsByMessage.get(messageId));
    }

    @Override
    public void insert(WorkflowSignalReceipt receipt) {
        if (signalReceiptsByMessage.putIfAbsent(receipt.messageId(), receipt) != null) {
            throw new WorkflowReceiptConflictException("Duplicate signal receipt: " + receipt.messageId(), null);
        }
    }
}
