package com.grab.redpanda.adapter.consumer;

public final class RedpandaDeadLetterHeaders {

    public static final String FAILED_CONSUMER_GROUP = "x-failed-consumer-group";
    public static final String FAILURE_CLASSIFICATION = "x-failure-classification";

    private RedpandaDeadLetterHeaders() {
    }
}
