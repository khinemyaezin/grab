package com.grab.framework.messaging.exception;

public final class UnsupportedBrokerMessageException extends NonRetryableBrokerMessageException {

    public UnsupportedBrokerMessageException(String message) {
        super(message);
    }

    public UnsupportedBrokerMessageException(String message, Throwable cause) {
        super(message, cause);
    }
}
