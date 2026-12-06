package io.workflow.domain.runtime.spi.persistence;

import java.util.Optional;

@FunctionalInterface
public interface WorkflowExecutionMetadataReader {

    Optional<WorkflowExecutionMetadata> findMetadata(String executionId);
}
