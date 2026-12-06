package com.grab.workflow.infrastructure.participant;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.workflow.participant.WorkflowStepReceiptStore;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public final class WorkflowStepReceiptRetention {

    private static final Logger log = Loggers.getLogger(WorkflowStepReceiptRetention.class);

    private final String moduleName;
    private final WorkflowStepReceiptStore receiptStore;
    private final TransactionTemplate transaction;
    private final Duration retention;
    private final int batchSize;
    private final Clock clock;

    public WorkflowStepReceiptRetention(
            String moduleName,
            WorkflowStepReceiptStore receiptStore,
            PlatformTransactionManager transactionManager,
            Duration retention,
            int batchSize
    ) {
        this(moduleName, receiptStore, transactionManager, retention, batchSize, Clock.systemUTC());
    }

    public WorkflowStepReceiptRetention(
            String moduleName,
            WorkflowStepReceiptStore receiptStore,
            PlatformTransactionManager transactionManager,
            Duration retention,
            int batchSize,
            Clock clock
    ) {
        this.moduleName = Objects.requireNonNull(moduleName, "moduleName");
        this.receiptStore = Objects.requireNonNull(receiptStore, "receiptStore");
        Objects.requireNonNull(transactionManager, "transactionManager");
        this.transaction = new TransactionTemplate(transactionManager);
        this.transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        this.retention = Objects.requireNonNull(retention, "retention");
        if (batchSize < 1) {
            throw new IllegalArgumentException("batchSize must be positive");
        }
        this.batchSize = batchSize;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public int purgeExpired() {
        Instant cutoff = clock.instant().minus(retention);
        Integer deleted = transaction.execute(status -> receiptStore.deleteRecordedBefore(cutoff, batchSize));
        int count = deleted == null ? 0 : deleted;
        if (count > 0) {
            log.info("Purged {} expired workflow step receipts for module {}", count, moduleName);
        }
        return count;
    }
}
