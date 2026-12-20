package com.grab.service.workflow.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.framework.id.impl.CommonId;
import com.grab.service.workflow.internal.config.WorkflowReadTransactional;
import com.grab.service.workflow.internal.model.WorkflowExecutionSummary;
import com.grab.service.workflow.internal.query.model.GetWorkflowRuntimeExecutionQuery;
import io.workflow.domain.runtime.security.ExactMatchScopeAuthorizer;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
public class GetWorkflowRuntimeExecutionQueryHandler
        implements QueryHandler<GetWorkflowRuntimeExecutionQuery, Optional<WorkflowExecutionSummary>> {

    private final WorkflowExecutionMetadataReader metadataReader;

    public GetWorkflowRuntimeExecutionQueryHandler(WorkflowExecutionMetadataReader metadataReader) {
        this.metadataReader = Objects.requireNonNull(metadataReader, "metadataReader");
    }

    @Override
    @WorkflowReadTransactional
    public Optional<WorkflowExecutionSummary> handle(GetWorkflowRuntimeExecutionQuery query) {
        String executionId = query.executionId().getValue();
        Optional<WorkflowExecutionMetadata> found = metadataReader.findMetadata(executionId);
        if (found.isEmpty()) {
            return Optional.empty();
        }
        WorkflowExecutionMetadata metadata = found.orElseThrow();
        if (query.callerScope() != null && !query.callerScope().isBlank()) {
            ExactMatchScopeAuthorizer.INSTANCE.authorize(metadata, query.callerScope());
        }
        return Optional.of(toSummary(metadata));
    }

    private WorkflowExecutionSummary toSummary(WorkflowExecutionMetadata metadata) {
        return new WorkflowExecutionSummary(
                new CommonId(metadata.executionId()),
                metadata.definitionName(),
                metadata.definitionVersion(),
                metadata.status().name(),
                metadata.createdAt(),
                metadata.updatedAt(),
                metadata.resultJson(),
                metadata.errorMessage(),
                metadata.failureReason()
        );
    }

    @Override
    public Class<GetWorkflowRuntimeExecutionQuery> getQueryType() {
        return GetWorkflowRuntimeExecutionQuery.class;
    }
}
