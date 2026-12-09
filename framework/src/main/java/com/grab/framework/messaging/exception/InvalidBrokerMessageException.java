package com.grab.framework.messaging.exception;

public final class InvalidBrokerMessageException extends NonRetryableBrokerMessageException {

    public InvalidBrokerMessageException(String message) {
        super(message);
    }

    public InvalidBrokerMessageException(String message, Throwable cause) {
        super(message, cause);
    }
}
