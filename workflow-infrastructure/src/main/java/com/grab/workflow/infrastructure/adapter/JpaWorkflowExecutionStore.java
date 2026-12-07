package com.grab.workflow.infrastructure.adapter;

import com.grab.workflow.infrastructure.entity.WorkflowExecutionEntity;
import com.grab.workflow.infrastructure.entity.WorkflowNodeExecutionEntity;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowNodeExecutionJpaRepository;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowStartReceiptJpaRepository;
import com.grab.workflow.infrastructure.serialization.JacksonWorkflowPayloadCodec;
import com.grab.workflow.infrastructure.serialization.WorkflowSnapshotCodec;
import io.workflow.domain.core.exception.WorkflowConcurrencyException;
import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.engine.state.NodeExecution;
import io.workflow.domain.engine.state.WorkflowExecutionState;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;
import org.springframework.dao.OptimisticLockingFailureException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class JpaWorkflowExecutionStore implements
        WorkflowExecutionRepository,
        WorkflowExecutionMetadataReader {

    private final WorkflowExecutionJpaRepository executionRepository;
    private final WorkflowNodeExecutionJpaRepository nodeRepository;
    private final WorkflowStartReceiptJpaRepository startReceiptRepository;
    private final JacksonWorkflowPayloadCodec payloadCodec;
    private final WorkflowSnapshotCodec snapshotCodec;

    public JpaWorkflowExecutionStore(
            WorkflowExecutionJpaRepository executionRepository,
            WorkflowNodeExecutionJpaRepository nodeRepository,
            WorkflowStartReceiptJpaRepository startReceiptRepository,
            JacksonWorkflowPayloadCodec payloadCodec
    ) {
        this.executionRepository = Objects.requireNonNull(executionRepository, "executionRepository");
        this.nodeRepository = Objects.requireNonNull(nodeRepository, "nodeRepository");
        this.startReceiptRepository = Objects.requireNonNull(startReceiptRepository, "startReceiptRepository");
        this.payloadCodec = Objects.requireNonNull(payloadCodec, "payloadCodec");
        this.snapshotCodec = new WorkflowSnapshotCodec(payloadCodec);
    }

    @Override
    public WorkflowStoredExecution create(WorkflowStoredExecution storedExecution) {
        Objects.requireNonNull(storedExecution, "storedExecution");
        WorkflowExecutionEntity entity = WorkflowExecutionEntity.empty();
        return persist(storedExecution, entity, Map.of());
    }

    @Override
    public WorkflowStoredExecution save(WorkflowStoredExecution storedExecution) {
        Objects.requireNonNull(storedExecution, "storedExecution");
        WorkflowExecutionState state = storedExecution.state();
        String executionId = state.executionId();
        Optional<WorkflowExecutionEntity> found = executionRepository.findById(executionId);
        WorkflowExecutionEntity entity = found
                .orElseThrow(() -> new WorkflowConcurrencyException(executionId, null));
        Long actualVersion = entity.getVersion();
        if (actualVersion != null && actualVersion != storedExecution.version()) {
            throw new WorkflowConcurrencyException(executionId, null);
        }
        long nextRevision = entity.getTransitionRevision() + 1;
        entity.setTransitionRevision(nextRevision);
        Map<String, WorkflowNodeExecutionEntity> existingNodes = loadExistingNodes(executionId);
        return persist(storedExecution, entity, existingNodes);
    }

    private Map<String, WorkflowNodeExecutionEntity> loadExistingNodes(String executionId) {
        List<WorkflowNodeExecutionEntity> rows = nodeRepository.findByExecutionIdOrderByNodeIdAsc(executionId);
        Map<String, WorkflowNodeExecutionEntity> byNodeId = new LinkedHashMap<>();
        for (WorkflowNodeExecutionEntity row : rows) {
            String nodeId = row.getNodeId();
            byNodeId.put(nodeId, row);
        }
        return byNodeId;
    }

    private WorkflowStoredExecution persist(
            WorkflowStoredExecution storedExecution,
            WorkflowExecutionEntity entity,
            Map<String, WorkflowNodeExecutionEntity> existingNodes
    ) {
        WorkflowExecutionState state = storedExecution.state();
        mapExecution(storedExecution, entity);
        try {
            WorkflowExecutionEntity saved = executionRepository.saveAndFlush(entity);
            String savedId = saved.getId();
            saveNodes(state, savedId, existingNodes);
            Long savedVersion = saved.getVersion();
            long nextVersion = savedVersion == null ? 0L : savedVersion;
            return new WorkflowStoredExecution(
                    storedExecution.callerScope(),
                    storedExecution.payloadVersion(),
                    storedExecution.idempotencyKey(),
                    state,
                    saved.getCreatedAt(),
                    saved.getUpdatedAt(),
                    nextVersion
            );
        } catch (OptimisticLockingFailureException exception) {
            throw new WorkflowConcurrencyException(state.executionId(), exception);
        }
    }

    @Override
    public Optional<WorkflowStoredExecution> find(String executionId, WorkflowDefinition<?, ?> definition) {
        Objects.requireNonNull(executionId, "executionId");
        Objects.requireNonNull(definition, "definition");
        Optional<WorkflowExecutionEntity> found = executionRepository.findForTransition(executionId);
        return found.map(entity -> toStored(entity, definition));
    }

    @Override
    public Optional<WorkflowExecutionMetadata> findMetadata(String executionId) {
        Objects.requireNonNull(executionId, "executionId");
        return executionRepository.findMetadata(executionId);
    }

    private void mapExecution(WorkflowStoredExecution storedExecution, WorkflowExecutionEntity entity) {
        WorkflowExecutionState state = storedExecution.state();
        entity.setId(state.executionId());
        entity.setDefinitionName(state.workflowName());
        entity.setDefinitionVersion(state.definitionVersion());
        entity.setPayloadVersion(storedExecution.payloadVersion());
        entity.setCallerScope(storedExecution.callerScope());
        entity.setStatus(state.status());
        entity.setInputJson(writeJson(state.input()));
        entity.setResultJson(writeJson(state.result()));
        entity.setOutputsJson(writeJson(state.outputs()));
        entity.setChoicesJson(writeJson(state.choices()));
        entity.setAcceptedSignalsJson(writeJson(state.acceptedSignals()));
        String failureReason = state.failureReason();
        entity.setErrorMessage(failureReason);
        entity.setFailureReason(failureReason);
        if (entity.getCreatedAt() == null) {
            entity.setCreatedAt(storedExecution.createdAt());
        }
        entity.setUpdatedAt(storedExecution.updatedAt());
    }

    private void saveNodes(
            WorkflowExecutionState state,
            String executionId,
            Map<String, WorkflowNodeExecutionEntity> existingNodes
    ) {
        for (NodeExecution node : state.nodes().values()) {
            saveNode(executionId, node, existingNodes);
        }
        for (NodeExecution node : state.compensationNodes().values()) {
            saveNode(executionId, node, existingNodes);
        }
        nodeRepository.flush();
    }

    private void saveNode(
            String executionId,
            NodeExecution node,
            Map<String, WorkflowNodeExecutionEntity> existingNodes
    ) {
        String nodeId = node.nodeId();
        WorkflowNodeExecutionEntity existing = existingNodes.get(nodeId);
        WorkflowNodeExecutionEntity entity = existing != null ? existing : WorkflowNodeExecutionEntity.empty();
        entity.setExecutionId(executionId);
        entity.setNodeId(nodeId);
        entity.setBranchId(node.phase().name());
        entity.setPhase(node.phase());
        entity.setLogicalOperationId(node.logicalOperationId());
        entity.setAttemptId(node.attemptId());
        entity.setStatus(node.status());
        entity.setAttempts(node.attempts());
        entity.setInputJson(writeJson(node.input()));
        entity.setOutputJson(writeJson(node.output()));
        entity.setNodeGeneration(node.generation());
        entity.setErrorMessage(node.error());
        entity.setDeadlineAt(node.deadline());
        entity.setRetryAt(node.retryAt());
        nodeRepository.save(entity);
    }

    private WorkflowStoredExecution toStored(WorkflowExecutionEntity entity, WorkflowDefinition<?, ?> definition) {
        String executionId = entity.getId();
        List<WorkflowNodeExecutionEntity> nodeEntities = nodeRepository.findByExecutionIdOrderByNodeIdAsc(executionId);
        WorkflowExecutionState state = snapshotCodec.restore(entity, nodeEntities, definition);
        String idempotencyKey = startReceiptRepository.findByExecutionId(executionId)
                .map(receipt -> receipt.getIdempotencyKey())
                .orElseThrow(() -> new IllegalStateException("Execution is missing its start receipt: " + executionId));
        Long entityVersion = entity.getVersion();
        long version = entityVersion == null ? 0L : entityVersion;
        return new WorkflowStoredExecution(
                entity.getCallerScope(),
                entity.getPayloadVersion(),
                idempotencyKey,
                state,
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                version
        );
    }

    private String writeJson(Object value) {
        if (value == null) {
            return null;
        }
        return payloadCodec.writeTyped(value);
    }
}
