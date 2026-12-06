package io.workflow.domain.runtime.security;

import io.workflow.domain.core.exception.WorkflowAuthorizationException;
import io.workflow.domain.runtime.spi.persistence.WorkflowExecutionMetadata;

import java.util.Objects;

public final class ExactMatchScopeAuthorizer {

    public static final ExactMatchScopeAuthorizer INSTANCE = new ExactMatchScopeAuthorizer();

    public void authorize(WorkflowExecutionMetadata metadata, String callerScope) {
        Objects.requireNonNull(metadata, "metadata");
        if (!metadata.callerScope().equals(callerScope)) {
            throw new WorkflowAuthorizationException("Workflow caller scope does not match execution scope");
        }
    }
}
