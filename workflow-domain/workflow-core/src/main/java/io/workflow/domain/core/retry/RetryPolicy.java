package io.workflow.domain.core.retry;

import io.workflow.domain.core.validation.WorkflowPreconditions;

import java.time.Duration;

public record RetryPolicy(
        int maxAttempts,
        Duration initialDelay,
        double multiplier,
        Duration maxDelay
) {

    public static final RetryPolicy DEFAULT = exponential(
            3,
            Duration.ofSeconds(1),
            2.0,
            Duration.ofSeconds(30)
    );

    public RetryPolicy {
        maxAttempts = WorkflowPreconditions.requirePositive(maxAttempts, "maxAttempts");
        initialDelay = WorkflowPreconditions.requirePositive(initialDelay, "initialDelay");
        maxDelay = WorkflowPreconditions.requirePositive(maxDelay, "maxDelay");
        if (maxDelay.compareTo(initialDelay) < 0) {
            throw new IllegalArgumentException("maxDelay must be at least initialDelay");
        }
        if (!Double.isFinite(multiplier) || multiplier < 1.0) {
            throw new IllegalArgumentException("multiplier must be finite and at least one");
        }
    }

    public static RetryPolicy exponential(int maxAttempts, Duration initialDelay, double multiplier, Duration maxDelay) {
        return new RetryPolicy(maxAttempts, initialDelay, multiplier, maxDelay);
    }

    public static RetryPolicy fixed(int maxAttempts, Duration delay) {
        return new RetryPolicy(maxAttempts, delay, 1.0, delay);
    }

    public static RetryPolicy noRetry() {
        return fixed(1, Duration.ofMillis(1));
    }

    public Duration delayForAttempt(int attempt) {
        WorkflowPreconditions.requirePositive(attempt, "attempt");
        double exponent = Math.min(attempt - 1, 30);
        long computed = (long) (initialDelay.toMillis() * Math.pow(multiplier, exponent));
        long capped = Math.min(maxDelay.toMillis(), computed);
        long bounded = Math.max(capped, initialDelay.toMillis());
        return Duration.ofMillis(bounded);
    }
}
