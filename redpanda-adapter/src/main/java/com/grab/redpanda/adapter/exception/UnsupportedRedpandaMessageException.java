package com.grab.redpanda.adapter.exception;

public final class UnsupportedRedpandaMessageException extends NonRetryableRedpandaException {

    public UnsupportedRedpandaMessageException(String message) {
        super(message);
    }
}
