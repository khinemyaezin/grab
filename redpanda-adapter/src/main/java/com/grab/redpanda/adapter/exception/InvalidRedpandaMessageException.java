package com.grab.redpanda.adapter.exception;

public final class InvalidRedpandaMessageException extends NonRetryableRedpandaException {

    public InvalidRedpandaMessageException(String message) {
        super(message);
    }

    public InvalidRedpandaMessageException(String message, Throwable cause) {
        super(message, cause);
    }
}
