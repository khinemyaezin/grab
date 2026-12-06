package com.grab.workflow.infrastructure.service;

import com.grab.framework.workflow.ExecutionStatus;
import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowHistoryJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowNodeExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowSignalReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowStartReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowTimerJpaRepository;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.data.domain.PageRequest;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class WorkflowRetentionCleanerTest {

    @Test
    void purgesOnlySafeTerminalStatusesInStrictForeignKeyOrder() {
        assertFalse(WorkflowRetentionCleaner.PURGEABLE_STATUSES.contains(ExecutionStatus.NEEDS_ATTENTION));
        assertFalse(WorkflowRetentionCleaner.PURGEABLE_STATUSES.contains(ExecutionStatus.RUNNING));
        assertFalse(WorkflowRetentionCleaner.PURGEABLE_STATUSES.contains(ExecutionStatus.COMPENSATING));

        WorkflowExecutionJpaRepository execRepo = mock(WorkflowExecutionJpaRepository.class);
        WorkflowNodeExecutionJpaRepository nodeRepo = mock(WorkflowNodeExecutionJpaRepository.class);
        WorkflowHistoryJpaRepository historyRepo = mock(WorkflowHistoryJpaRepository.class);
        WorkflowTimerJpaRepository timerRepo = mock(WorkflowTimerJpaRepository.class);
        WorkflowSignalReceiptJpaRepository signalRepo = mock(WorkflowSignalReceiptJpaRepository.class);
        WorkflowStartReceiptJpaRepository startRepo = mock(WorkflowStartReceiptJpaRepository.class);

        Instant now = Instant.parse("2026-12-31T00:00:00Z");
        Duration ttl = Duration.ofDays(30);
        Instant cutoff = now.minus(ttl);

        WorkflowExecutionEntity entity = WorkflowExecutionEntity.empty();
        entity.setId("exec-old-1");
        entity.setStatus(ExecutionStatus.COMPLETED);
        when(execRepo.findByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
                WorkflowRetentionCleaner.PURGEABLE_STATUSES,
                cutoff,
                PageRequest.of(0, 100)
        )).thenReturn(List.of(entity));

        WorkflowRetentionCleaner cleaner = new WorkflowRetentionCleaner(
                execRepo,
                nodeRepo,
                historyRepo,
                timerRepo,
                signalRepo,
                startRepo,
                new NoOpTxManager(),
                ttl,
                100,
                Clock.fixed(now, ZoneOffset.UTC)
        );

        int purged = cleaner.purgeExpired();
        assertEquals(1, purged);

        List<String> expectedIds = List.of("exec-old-1");
        InOrder order = inOrder(timerRepo, historyRepo, signalRepo, startRepo, nodeRepo, execRepo);
        order.verify(timerRepo).deleteByExecutionIdIn(expectedIds);
        order.verify(historyRepo).deleteByExecutionIdIn(expectedIds);
        order.verify(signalRepo).deleteByExecutionIdIn(expectedIds);
        order.verify(startRepo).deleteByExecutionIdIn(expectedIds);
        order.verify(nodeRepo).deleteByExecutionIdIn(expectedIds);
        order.verify(execRepo).deleteAllByIdInBatch(expectedIds);
    }

    private static final class NoOpTxManager implements PlatformTransactionManager {
        @Override
        public TransactionStatus getTransaction(TransactionDefinition definition) {
            return new SimpleTransactionStatus();
        }

        @Override
        public void commit(TransactionStatus status) {
        }

        @Override
        public void rollback(TransactionStatus status) {
        }
    }
}
