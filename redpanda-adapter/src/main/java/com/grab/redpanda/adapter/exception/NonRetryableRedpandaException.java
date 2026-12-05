package com.grab.redpanda.adapter.exception;

public abstract class NonRetryableRedpandaException extends RuntimeException {

    protected NonRetryableRedpandaException(String message) {
        super(message);
    }

    protected NonRetryableRedpandaException(String message, Throwable cause) {
        super(message, cause);
    }
}
