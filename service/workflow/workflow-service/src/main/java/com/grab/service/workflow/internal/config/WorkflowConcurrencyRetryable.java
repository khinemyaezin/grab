package com.grab.service.workflow.internal.config;

import io.workflow.domain.core.exception.WorkflowConcurrencyException;
import io.workflow.domain.core.exception.WorkflowReceiptConflictException;
import org.springframework.retry.annotation.Backoff;
import org.springframework.retry.annotation.Retryable;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Retryable(
        retryFor = {
                WorkflowConcurrencyException.class,
                WorkflowReceiptConflictException.class
        },
        maxAttempts = 3,
        backoff = @Backoff(delay = 25, multiplier = 2, maxDelay = 200, random = true)
)
public @interface WorkflowConcurrencyRetryable {
}
