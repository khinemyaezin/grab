package com.grab.redpanda.adapter.message;

public final class RedpandaHeaders {

    public static final String EVENT_ID = "event-id";
    public static final String EVENT_TYPE = "event-type";
    public static final String SCHEMA_VERSION = "schema-version";
    public static final String OCCURRED_AT = "occurred-at";
    public static final String TRACE_ID = "trace-id";
    public static final String CONTENT_TYPE = "content-type";
    public static final String JSON_CONTENT_TYPE = "application/json";
    public static final String FAILED_CONSUMER_GROUP = "x-failed-consumer-group";
    public static final String FAILURE_CLASSIFICATION = "x-failure-classification";

    private RedpandaHeaders() {
    }
}
