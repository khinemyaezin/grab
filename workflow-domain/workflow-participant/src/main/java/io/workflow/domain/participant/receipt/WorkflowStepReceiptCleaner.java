package io.workflow.domain.participant.receipt;

import java.time.Instant;

@FunctionalInterface
public interface WorkflowStepReceiptCleaner {

    int deleteRecordedBefore(Instant cutoff, int batchSize);
}
