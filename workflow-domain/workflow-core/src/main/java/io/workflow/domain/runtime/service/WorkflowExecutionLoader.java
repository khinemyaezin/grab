package io.workflow.domain.runtime.service;

import io.workflow.domain.definition.model.WorkflowDefinition;
import io.workflow.domain.runtime.registry.WorkflowDefinitionCatalog;
import io.workflow.domain.runtime.security.ExactMatchScopeAuthorizer;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadataReader;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionRepository;
import io.workflow.domain.runtime.spi.persistence.WorkflowStoredExecution;

import java.util.Objects;

public final class WorkflowExecutionLoader {

    private final WorkflowDefinitionCatalog definitionCatalog;
    private final WorkflowExecutionRepository executionRepository;
    private final WorkflowExecutionMetadataReader metadataReader;
    private final ExactMatchScopeAuthorizer scopeAuthorizer;

    public WorkflowExecutionLoader(
            WorkflowDefinitionCatalog definitionCatalog,
            WorkflowExecutionRepository executionRepository,
            WorkflowExecutionMetadataReader metadataReader,
            ExactMatchScopeAuthorizer scopeAuthorizer
    ) {
        this.definitionCatalog = Objects.requireNonNull(definitionCatalog, "definitionCatalog");
        this.executionRepository = Objects.requireNonNull(executionRepository, "executionRepository");
        this.metadataReader = Objects.requireNonNull(metadataReader, "metadataReader");
        this.scopeAuthorizer = Objects.requireNonNull(scopeAuthorizer, "scopeAuthorizer");
    }

    public WorkflowExecutionMetadata requireMetadata(String executionId) {
        return metadataReader.findMetadata(executionId)
                .orElseThrow(() -> new IllegalArgumentException("Workflow execution was not found: " + executionId));
    }

    public WorkflowExecutionMetadata requireAuthorizedMetadata(String executionId, String callerScope) {
        WorkflowExecutionMetadata metadata = requireMetadata(executionId);
        scopeAuthorizer.authorize(metadata, callerScope);
        return metadata;
    }

    public LoadedExecution load(WorkflowExecutionMetadata metadata) {
        WorkflowDefinition<?, ?> definition = definitionCatalog.require(
                metadata.definitionName(),
                metadata.definitionVersion()
        );
        WorkflowStoredExecution stored = executionRepository.find(metadata.executionId(), definition)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Workflow execution was not found: " + metadata.executionId()
                ));
        return new LoadedExecution(definition, stored);
    }

    public record LoadedExecution(WorkflowDefinition<?, ?> definition, WorkflowStoredExecution stored) {
    }
}
