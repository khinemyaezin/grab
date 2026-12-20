package com.grab.service.workflow.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.framework.id.impl.CommonId;
import com.grab.service.workflow.internal.config.WorkflowReadTransactional;
import com.grab.service.workflow.internal.model.WorkflowNodeView;
import com.grab.service.workflow.internal.query.model.ListWorkflowRuntimeNodesQuery;
import com.grab.workflow.infrastructure.entity.WorkflowNodeExecutionEntity;
import com.grab.workflow.infrastructure.repository.jpa.WorkflowNodeExecutionJpaRepository;
import io.workflow.domain.runtime.security.ExactMatchScopeAuthorizer;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Component
public class ListWorkflowRuntimeNodesQueryHandler
        implements QueryHandler<ListWorkflowRuntimeNodesQuery, List<WorkflowNodeView>> {

    private final WorkflowExecutionMetadataReader metadataReader;
    private final WorkflowNodeExecutionJpaRepository nodeRepository;

    public ListWorkflowRuntimeNodesQueryHandler(
            WorkflowExecutionMetadataReader metadataReader,
            WorkflowNodeExecutionJpaRepository nodeRepository
    ) {
        this.metadataReader = Objects.requireNonNull(metadataReader, "metadataReader");
        this.nodeRepository = Objects.requireNonNull(nodeRepository, "nodeRepository");
    }

    @Override
    @WorkflowReadTransactional
    public List<WorkflowNodeView> handle(ListWorkflowRuntimeNodesQuery query) {
        String executionId = query.executionId().getValue();
        Optional<WorkflowExecutionMetadata> found = metadataReader.findMetadata(executionId);
        if (found.isEmpty()) {
            return List.of();
        }
        WorkflowExecutionMetadata metadata = found.orElseThrow();
        if (query.callerScope() != null && !query.callerScope().isBlank()) {
            ExactMatchScopeAuthorizer.INSTANCE.authorize(metadata, query.callerScope());
        }
        List<WorkflowNodeExecutionEntity> entities = nodeRepository.findByExecutionIdOrderByNodeIdAsc(executionId);
        return entities.stream()
                .map(this::toView)
                .toList();
    }

    private WorkflowNodeView toView(WorkflowNodeExecutionEntity node) {
        return new WorkflowNodeView(
                new CommonId(node.getExecutionId()),
                node.getNodeId(),
                node.getBranchId(),
                node.getStatus().name(),
                node.getAttempts(),
                node.getDeadlineAt(),
                node.getRetryAt(),
                node.getErrorMessage()
        );
    }

    @Override
    public Class<ListWorkflowRuntimeNodesQuery> getQueryType() {
        return ListWorkflowRuntimeNodesQuery.class;
    }
}
