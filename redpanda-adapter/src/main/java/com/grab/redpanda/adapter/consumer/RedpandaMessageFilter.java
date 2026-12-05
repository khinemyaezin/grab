package com.grab.redpanda.adapter.consumer;

public interface RedpandaMessageFilter {

    FilterDecision evaluate(String eventType, int schemaVersion);

    enum FilterDecision {
        ACCEPT,
        SKIP,
        REJECT
    }
}
