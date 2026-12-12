package com.grab.framework.messaging.message;

public final class BrokerHeaders {

    public static final String EVENT_ID = "event-id";
    public static final String EVENT_TYPE = "event-type";
    public static final String SCHEMA_VERSION = "schema-version";
    public static final String OCCURRED_AT = "occurred-at";
    public static final String TRACE_ID = "trace-id";
    public static final String CONTENT_TYPE = "content-type";
    public static final String JSON_CONTENT_TYPE = "application/json";
    public static final String TARGET_RECIPIENT_ID = "target-recipient-id";
    public static final String TARGET_SCOPE_ID = "target-scope-id";
    public static final String EVENT_NAME = "event-name";
    public static final String ACTOR = "X-Authenticated-Actor";

    private BrokerHeaders() {
    }
}
