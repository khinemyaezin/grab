package com.grab.workflow.infrastructure.service;

import com.grab.workflow.infrastructure.entity.WorkflowTimerEntity;
import com.grab.workflow.infrastructure.entity.WorkflowTimerStatus;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowTimerJpaRepository;
import io.workflow.domain.core.status.TimerPurpose;
import io.workflow.domain.engine.message.WorkflowTimer;
import io.workflow.domain.engine.message.WorkflowTimerIntent;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerClaim;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerLeaseStore;
import io.workflow.domain.runtime.spi.timer.WorkflowTimerScheduler;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

public final class JpaWorkflowTimerScheduler implements WorkflowTimerScheduler, WorkflowTimerLeaseStore {

    private final WorkflowTimerJpaRepository repository;

    public JpaWorkflowTimerScheduler(WorkflowTimerJpaRepository repository) {
        this.repository = Objects.requireNonNull(repository, "repository");
    }

    @Override
    public void schedule(String executionId, List<WorkflowTimerIntent> timers) {
        Objects.requireNonNull(executionId, "executionId");
        Objects.requireNonNull(timers, "timers");
        for (WorkflowTimerIntent timer : timers) {
            String purposeName = timer.purpose().name();
            boolean exists = repository.existsByExecutionIdAndNodeIdAndNodeGenerationAndPurposeAndPhase(
                    executionId,
                    timer.nodeId(),
                    timer.generation(),
                    purposeName,
                    timer.phase()
            );
            if (exists) {
                continue;
            }
            WorkflowTimerEntity entity = WorkflowTimerEntity.scheduled();
            entity.setExecutionId(executionId);
            entity.setNodeId(timer.nodeId());
            entity.setNodeGeneration(timer.generation());
            entity.setLogicalOperationId(timer.logicalOperationId());
            entity.setPhase(timer.phase());
            entity.setPurpose(purposeName);
            entity.setDueAt(timer.dueAt());
            entity.setStatus(WorkflowTimerStatus.SCHEDULED);
            repository.save(entity);
        }
        repository.flush();
    }

    @Override
    public List<WorkflowTimerClaim> claimDue(Instant now, int limit, Duration lease) {
        Objects.requireNonNull(now, "now");
        Objects.requireNonNull(lease, "lease");
        if (lease.isNegative() || lease.isZero()) {
            throw new IllegalArgumentException("lease must be positive");
        }
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be positive");
        }
        PageRequest pageRequest = PageRequest.of(0, limit);
        List<WorkflowTimerEntity> scheduled = repository.findByStatusAndDueAtLessThanEqualOrderByDueAtAsc(
                WorkflowTimerStatus.SCHEDULED,
                now,
                pageRequest
        );
        List<WorkflowTimerEntity> entities = new ArrayList<>(scheduled);
        int remainingCount = limit - entities.size();
        if (remainingCount > 0) {
            Pageable remaining = PageRequest.of(0, remainingCount);
            List<WorkflowTimerEntity> expiredClaims = repository
                    .findByStatusAndLeaseExpiresAtLessThanEqualOrderByDueAtAsc(
                            WorkflowTimerStatus.CLAIMED,
                            now,
                            remaining
                    );
            entities.addAll(expiredClaims);
        }
        Instant leaseExpiresAt = now.plus(lease);
        List<WorkflowTimerClaim> claims = new ArrayList<>();
        for (WorkflowTimerEntity entity : entities) {
            WorkflowTimerClaim claim = claimEntity(entity, now, leaseExpiresAt);
            claims.add(claim);
        }
        repository.flush();
        return List.copyOf(claims);
    }

    @Override
    public boolean isCurrent(WorkflowTimerClaim claim, Instant now) {
        Objects.requireNonNull(claim, "claim");
        Objects.requireNonNull(now, "now");
        Long timerId = parseTimerId(claim.timerId());
        if (timerId == null) {
            return false;
        }
        Optional<WorkflowTimerEntity> found = repository.findByIdForUpdate(timerId);
        if (found.isEmpty()) {
            return false;
        }
        WorkflowTimerEntity entity = found.get();
        Instant leaseExpiresAt = entity.getLeaseExpiresAt();
        return entity.getStatus() == WorkflowTimerStatus.CLAIMED
                && Objects.equals(entity.getClaimToken(), claim.leaseOwner())
                && leaseExpiresAt != null
                && now.isBefore(leaseExpiresAt);
    }

    @Override
    public void markFired(WorkflowTimerClaim claim) {
        Objects.requireNonNull(claim, "claim");
        Long timerId = parseTimerId(claim.timerId());
        if (timerId == null) {
            return;
        }
        Optional<WorkflowTimerEntity> found = repository.findByIdForUpdate(timerId);
        if (found.isEmpty()) {
            return;
        }
        WorkflowTimerEntity entity = found.get();
        boolean isOwnedClaim = entity.getStatus() == WorkflowTimerStatus.CLAIMED
                && Objects.equals(entity.getClaimToken(), claim.leaseOwner());
        if (!isOwnedClaim) {
            return;
        }
        entity.setStatus(WorkflowTimerStatus.FIRED);
        entity.setClaimToken(null);
        entity.setLeaseExpiresAt(null);
        repository.flush();
    }

    private static WorkflowTimerClaim claimEntity(
            WorkflowTimerEntity entity,
            Instant now,
            Instant leaseExpiresAt
    ) {
        UUID tokenUuid = UUID.randomUUID();
        String leaseOwner = tokenUuid.toString();
        entity.setStatus(WorkflowTimerStatus.CLAIMED);
        entity.setClaimedAt(now);
        entity.setClaimToken(leaseOwner);
        entity.setLeaseExpiresAt(leaseExpiresAt);
        int generation = Math.toIntExact(entity.getNodeGeneration());
        TimerPurpose purpose = TimerPurpose.valueOf(entity.getPurpose());
        WorkflowTimer timer = new WorkflowTimer(
                entity.getNodeId(),
                entity.getLogicalOperationId(),
                purpose,
                generation,
                entity.getDueAt(),
                entity.getPhase()
        );
        String timerId = String.valueOf(entity.getId());
        return new WorkflowTimerClaim(
                timerId,
                entity.getExecutionId(),
                timer,
                leaseOwner,
                leaseExpiresAt
        );
    }

    private static Long parseTimerId(String rawId) {
        if (rawId == null || rawId.isBlank()) {
            return null;
        }
        try {
            return Long.valueOf(rawId);
        } catch (NumberFormatException exception) {
            return null;
        }
    }
}
