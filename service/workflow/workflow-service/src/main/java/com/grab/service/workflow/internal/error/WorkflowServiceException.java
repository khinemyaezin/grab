package com.grab.service.workflow.internal.error;

import com.grab.framework.exception.DomainException;
import io.workflow.domain.core.exception.WorkflowAuthorizationException;
import io.workflow.domain.core.exception.WorkflowConcurrencyException;
import io.workflow.domain.core.exception.WorkflowCorrelationException;
import io.workflow.domain.core.exception.WorkflowDefinitionException;
import io.workflow.domain.core.exception.WorkflowIdempotencyConflictException;
import io.workflow.domain.core.exception.WorkflowReceiptConflictException;

import java.util.function.Supplier;

public final class WorkflowServiceException extends DomainException {

    private WorkflowServiceException(WorkflowServiceError error, RuntimeException cause) {
        super(error, cause.getMessage(), cause);
    }

    public static <T> T translate(Supplier<T> operation) {
        try {
            return operation.get();
        } catch (WorkflowIdempotencyConflictException exception) {
            throw new WorkflowServiceException(new WorkflowServiceError.Conflict(), exception);
        } catch (WorkflowCorrelationException | WorkflowDefinitionException exception) {
            throw new WorkflowServiceException(new WorkflowServiceError.InvalidCorrelation(), exception);
        } catch (WorkflowConcurrencyException | WorkflowReceiptConflictException exception) {
            throw new WorkflowServiceException(new WorkflowServiceError.ConcurrentUpdate(), exception);
        } catch (WorkflowAuthorizationException | SecurityException exception) {
            throw new WorkflowServiceException(new WorkflowServiceError.Forbidden(), exception);
        }
    }
}
