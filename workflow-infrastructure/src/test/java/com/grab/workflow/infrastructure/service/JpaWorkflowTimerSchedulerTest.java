package com.grab.workflow.infrastructure.service;

import com.grab.workflow.infrastructure.entity.WorkflowTimerEntity;
import com.grab.workflow.infrastructure.entity.WorkflowTimerStatus;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowTimerJpaRepository;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.core.status.WorkflowPhase;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageRequest;

import java.lang.reflect.Field;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JpaWorkflowTimerSchedulerTest {

    private static final Instant NOW = Instant.parse("2026-12-07T12:00:00Z");

    @Mock
    private WorkflowTimerJpaRepository timerRepository;

    private JpaWorkflowTimerScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new JpaWorkflowTimerScheduler(timerRepository);
    }

    @Test
    void schedule_existingAndNewIntents_savesOnlyMissingTimers() {
        WorkflowTimerIntent existingIntent = new WorkflowTimerIntent(
                "node-1",
                "op-1",
                TimerPurpose.RETRY,
                1,
                NOW.plusSeconds(10),
                WorkflowPhase.FORWARD
        );
        WorkflowTimerIntent newIntent = new WorkflowTimerIntent(
                "node-2",
                "op-2",
                TimerPurpose.DEADLINE,
                1,
                NOW.plusSeconds(30),
                WorkflowPhase.FORWARD
        );

        when(timerRepository.existsByExecutionIdAndNodeIdAndNodeGenerationAndPurposeAndPhase(
                "exec-1", "node-1", 1L, "RETRY", WorkflowPhase.FORWARD
        )).thenReturn(true);
        when(timerRepository.existsByExecutionIdAndNodeIdAndNodeGenerationAndPurposeAndPhase(
                "exec-1", "node-2", 1L, "DEADLINE", WorkflowPhase.FORWARD
        )).thenReturn(false);

        scheduler.schedule("exec-1", List.of(existingIntent, newIntent));

        verify(timerRepository, times(1)).save(any(WorkflowTimerEntity.class));
        verify(timerRepository, times(1)).flush();
    }

    @Test
    void claimDue_scheduledAndExpiredClaims_claimsUpToLimit() throws Exception {
        WorkflowTimerEntity dueScheduled = timerEntity(
                10L, "exec-1", "node-1", WorkflowTimerStatus.SCHEDULED, null, null
        );
        WorkflowTimerEntity expiredClaim = timerEntity(
                11L,
                "exec-2",
                "node-2",
                WorkflowTimerStatus.CLAIMED,
                "old-token",
                NOW.minusSeconds(5)
        );

        when(timerRepository.findByStatusAndDueAtLessThanEqualOrderByDueAtAsc(
                WorkflowTimerStatus.SCHEDULED,
                NOW,
                PageRequest.of(0, 2)
        )).thenReturn(List.of(dueScheduled));
        when(timerRepository.findByStatusAndLeaseExpiresAtLessThanEqualOrderByDueAtAsc(
                WorkflowTimerStatus.CLAIMED,
                NOW,
                PageRequest.of(0, 1)
        )).thenReturn(List.of(expiredClaim));

        List<WorkflowTimerClaim> claims = scheduler.claimDue(NOW, 2, Duration.ofSeconds(30));

        assertEquals(2, claims.size());
        assertEquals("10", claims.get(0).timerId());
        assertEquals("11", claims.get(1).timerId());
        assertEquals(WorkflowTimerStatus.CLAIMED, dueScheduled.getStatus());
        assertNotNull(dueScheduled.getClaimToken());
        assertEquals(NOW.plusSeconds(30), dueScheduled.getLeaseExpiresAt());
        verify(timerRepository, times(1)).flush();
    }

    @Test
    void isCurrentAndMarkFired_validExpiredAndInvalidIds_enforcesLeaseOwnership() throws Exception {
        WorkflowTimerEntity claimed = timerEntity(
                42L,
                "exec-1",
                "node-1",
                WorkflowTimerStatus.CLAIMED,
                "owner-1",
                NOW.plusSeconds(20)
        );
        when(timerRepository.findByIdForUpdate(42L)).thenReturn(Optional.of(claimed));

        WorkflowTimer timer = new WorkflowTimer(
                "node-1",
                "op-1",
                TimerPurpose.RETRY,
                1,
                NOW,
                WorkflowPhase.FORWARD
        );
        WorkflowTimerClaim validClaim = new WorkflowTimerClaim(
                "42", "exec-1", timer, "owner-1", NOW.plusSeconds(20)
        );
        WorkflowTimerClaim wrongOwner = new WorkflowTimerClaim(
                "42", "exec-1", timer, "owner-2", NOW.plusSeconds(20)
        );
        WorkflowTimerClaim malformedId = new WorkflowTimerClaim(
                "not-a-number", "exec-1", timer, "owner-1", NOW.plusSeconds(20)
        );

        assertTrue(scheduler.isCurrent(validClaim, NOW));
        assertFalse(scheduler.isCurrent(validClaim, NOW.plusSeconds(20)));
        assertFalse(scheduler.isCurrent(wrongOwner, NOW));
        assertFalse(scheduler.isCurrent(malformedId, NOW));

        scheduler.markFired(wrongOwner);
        assertEquals(WorkflowTimerStatus.CLAIMED, claimed.getStatus());

        scheduler.markFired(validClaim);
        assertEquals(WorkflowTimerStatus.FIRED, claimed.getStatus());
        assertNull(claimed.getClaimToken());
        assertNull(claimed.getLeaseExpiresAt());
    }

    private static WorkflowTimerEntity timerEntity(
            Long id,
            String executionId,
            String nodeId,
            WorkflowTimerStatus status,
            String claimToken,
            Instant leaseExpiresAt
    ) throws Exception {
        WorkflowTimerEntity entity = WorkflowTimerEntity.scheduled();
        Field idField = WorkflowTimerEntity.class.getDeclaredField("id");
        idField.setAccessible(true);
        idField.set(entity, id);
        entity.setExecutionId(executionId);
        entity.setNodeId(nodeId);
        entity.setNodeGeneration(1L);
        entity.setLogicalOperationId("op-" + id);
        entity.setPhase(WorkflowPhase.FORWARD);
        entity.setPurpose(TimerPurpose.RETRY.name());
        entity.setDueAt(NOW.minusSeconds(1));
        entity.setStatus(status);
        entity.setClaimToken(claimToken);
        entity.setLeaseExpiresAt(leaseExpiresAt);
        return entity;
    }
}
