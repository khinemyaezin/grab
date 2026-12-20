package io.workflow.domain.testkit;

import io.workflow.domain.engine.message.WorkflowDispatch;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.participant.receipt.WorkflowStepReceipt;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptCleaner;
import io.workflow.domain.participant.receipt.WorkflowStepReceiptRepository;
import io.workflow.domain.runtime.spi.dispatch.WorkflowDispatchPublisher;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerScheduler;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryWorkflowInfrastructure implements
        WorkflowDispatchPublisher,
        WorkflowTimerScheduler,
        WorkflowStepReceiptRepository,
        WorkflowStepReceiptCleaner {

    private final List<WorkflowDispatch> publishedDispatches = new ArrayList<>();
    private final List<WorkflowTimerIntent> scheduledTimers = new ArrayList<>();
    private final Map<String, WorkflowStepReceipt> stepReceipts = new LinkedHashMap<>();

    @Override
    public void publish(String executionId, List<WorkflowDispatch> dispatches) {
        publishedDispatches.addAll(dispatches);
    }

    @Override
    public void schedule(String executionId, List<WorkflowTimerIntent> timers) {
        scheduledTimers.addAll(timers);
    }

    @Override
    public Optional<WorkflowStepReceipt> findByLogicalOperationId(String logicalOperationId) {
        return Optional.ofNullable(stepReceipts.get(logicalOperationId));
    }

    @Override
    public boolean saveIfAbsent(WorkflowStepReceipt receipt) {
        return stepReceipts.putIfAbsent(receipt.logicalOperationId(), receipt) == null;
    }

    @Override
    public int deleteRecordedBefore(Instant cutoff, int batchSize) {
        int removed = 0;
        Iterator<Map.Entry<String, WorkflowStepReceipt>> iterator = stepReceipts.entrySet().iterator();
        while (iterator.hasNext() && removed < batchSize) {
            if (iterator.next().getValue().recordedAt().isBefore(cutoff)) {
                iterator.remove();
                removed++;
            }
        }
        return removed;
    }

    public List<WorkflowDispatch> publishedDispatches() {
        return List.copyOf(publishedDispatches);
    }

    public List<WorkflowTimerIntent> scheduledTimers() {
        return List.copyOf(scheduledTimers);
    }
}
