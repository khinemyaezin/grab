package com.grab.framework.messaging.exception;

public abstract sealed class NonRetryableBrokerMessageException extends RuntimeException
        permits InvalidBrokerMessageException, UnsupportedBrokerMessageException {

    protected NonRetryableBrokerMessageException(String message) {
        super(message);
    }

    protected NonRetryableBrokerMessageException(String message, Throwable cause) {
        super(message, cause);
    }
}
