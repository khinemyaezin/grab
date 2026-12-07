package com.grab.workflow.infrastructure.service;

import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowNodeExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowSignalReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowStartReceiptJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowTimerJpaRepository;
import io.workflow.domain.core.status.ExecutionStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WorkflowRetentionCleanerTest {

    @Mock
    private WorkflowExecutionJpaRepository executionRepository;

    @Mock
    private WorkflowNodeExecutionJpaRepository nodeRepository;

    @Mock
    private WorkflowTimerJpaRepository timerRepository;

    @Mock
    private WorkflowSignalReceiptJpaRepository signalReceiptRepository;

    @Mock
    private WorkflowStartReceiptJpaRepository startReceiptRepository;

    @Mock
    private PlatformTransactionManager transactionManager;

    @Test
    void purgeExpired_terminalExecutions_deletesInStrictForeignKeyOrder() {
        assertFalse(WorkflowRetentionCleaner.PURGEABLE_STATUSES.contains(ExecutionStatus.NEEDS_ATTENTION));
        assertFalse(WorkflowRetentionCleaner.PURGEABLE_STATUSES.contains(ExecutionStatus.RUNNING));
        assertFalse(WorkflowRetentionCleaner.PURGEABLE_STATUSES.contains(ExecutionStatus.COMPENSATING));

        Instant now = Instant.parse("2026-12-31T00:00:00Z");
        Duration ttl = Duration.ofDays(30);
        Instant cutoff = now.minus(ttl);

        WorkflowExecutionEntity entity = WorkflowExecutionEntity.empty();
        entity.setId("exec-old-1");
        entity.setStatus(ExecutionStatus.COMPLETED);

        when(transactionManager.getTransaction(any(TransactionDefinition.class)))
                .thenReturn(new SimpleTransactionStatus());
        when(executionRepository.findByStatusInAndUpdatedAtBeforeOrderByUpdatedAtAsc(
                WorkflowRetentionCleaner.PURGEABLE_STATUSES,
                cutoff,
                PageRequest.of(0, 100)
        )).thenReturn(List.of(entity));

        WorkflowRetentionCleaner cleaner = new WorkflowRetentionCleaner(
                executionRepository,
                nodeRepository,
                timerRepository,
                signalReceiptRepository,
                startReceiptRepository,
                transactionManager,
                ttl,
                100,
                Clock.fixed(now, ZoneOffset.UTC)
        );

        int purged = cleaner.purgeExpired();
        assertEquals(1, purged);

        List<String> expectedIds = List.of("exec-old-1");
        InOrder order = inOrder(
                timerRepository,
                signalReceiptRepository,
                startReceiptRepository,
                nodeRepository,
                executionRepository
        );
        order.verify(timerRepository).deleteByExecutionIdIn(expectedIds);
        order.verify(signalReceiptRepository).deleteByExecutionIdIn(expectedIds);
        order.verify(startReceiptRepository).deleteByExecutionIdIn(expectedIds);
        order.verify(nodeRepository).deleteByExecutionIdIn(expectedIds);
        order.verify(executionRepository).deleteAllByIdInBatch(expectedIds);
        verify(transactionManager).commit(any(TransactionStatus.class));
    }
}
