package com.grab.workflow.infrastructure.service;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.workflow.ExecutionStatus;
import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowHistoryJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowNodeExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowSignalReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowStartReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowTimerJpaRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class WorkflowRetentionCleaner {

    private static final Logger log = Loggers.getLogger(WorkflowRetentionCleaner.class);

    public static final List<ExecutionStatus> PURGEABLE_STATUSES = List.of(
            ExecutionStatus.COMPLETED,
            ExecutionStatus.COMPENSATED,
            ExecutionStatus.CANCELLED
    );

    private final WorkflowExecutionJpaRepository executionRepository;
    private final WorkflowNodeExecutionJpaRepository nodeRepository;
    private final WorkflowHistoryJpaRepository historyRepository;
    private final WorkflowTimerJpaRepository timerRepository;
    private final WorkflowSignalReceiptJpaRepository signalReceiptRepository;
    private final WorkflowStartReceiptJpaRepository startReceiptRepository;
    private final TransactionTemplate transaction;
    private final Duration retention;
    private final int batchSize;
    private final Clock clock;

    public WorkflowRetentionCleaner(
            WorkflowExecutionJpaRepository executionRepository,
            WorkflowNodeExecutionJpaRepository nodeRepository,
            WorkflowHistoryJpaRepository historyRepository,
            WorkflowTimerJpaRepository timerRepository,
            WorkflowSignalReceiptJpaRepository signalReceiptRepository,
            WorkflowStartReceiptJpaRepository startReceiptRepository,
            PlatformTransactionManager transactionManager,
            Duration retention,
            int batchSize,
            Clock clock
    ) {
        this.executionRepository = Objects.requireNonNull(executionRepository, "executionRepository");
        this.nodeRepository = Objects.requireNonNull(nodeRepository, "nodeRepository");
        this.historyRepository = Objects.requireNonNull(historyRepository, "historyRepository");
        this.timerRepository = Objects.requireNonNull(timerRepository, "timerRepository");
        this.signalReceiptRepository = Objects.requireNonNull(signalReceiptRepository, "signalReceiptRepository");
        this.startReceiptRepository = Objects.requireNonNull(startReceiptRepository, "startReceiptRepository");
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
        Integer purged = transaction.execute(status -> purgeBatch(cutoff));
        int count = purged == null ? 0 : purged;
        if (count > 0) {
            log.info("Purged {} expired terminal workflow executions older than {}", count, cutoff);
        }
        return count;
    }

    private int purgeBatch(Instant cutoff) {
        PageRequest page = PageRequest.of(0, batchSize);
        List<WorkflowExecutionEntity> candidates = executionRepository
                .findByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(PURGEABLE_STATUSES, cutoff, page);
        if (candidates.isEmpty()) {
            return 0;
        }
        List<String> executionIds = new ArrayList<>();
        for (WorkflowExecutionEntity entity : candidates) {
            executionIds.add(entity.getId());
        }
        timerRepository.deleteByExecutionIdIn(executionIds);
        historyRepository.deleteByExecutionIdIn(executionIds);
        signalReceiptRepository.deleteByExecutionIdIn(executionIds);
        startReceiptRepository.deleteByExecutionIdIn(executionIds);
        nodeRepository.deleteByExecutionIdIn(executionIds);
        executionRepository.deleteAllByIdInBatch(executionIds);
        return executionIds.size();
    }
}
