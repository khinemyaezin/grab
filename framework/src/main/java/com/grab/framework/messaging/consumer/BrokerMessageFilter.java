package com.grab.framework.messaging.consumer;

public interface BrokerMessageFilter {

    FilterDecision evaluate(String eventType, int schemaVersion);

    static BrokerMessageFilter acceptAll() {
        return (eventType, schemaVersion) -> FilterDecision.ACCEPT;
    }

    enum FilterDecision {
        ACCEPT,
        SKIP,
        REJECT
    }
}
