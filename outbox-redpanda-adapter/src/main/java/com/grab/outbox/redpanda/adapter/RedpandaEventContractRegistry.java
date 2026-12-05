package com.grab.outbox.redpanda.adapter;

import com.grab.framework.domain.Event;

import java.util.Optional;

public interface RedpandaEventContractRegistry {

    Optional<RedpandaEventContract<?>> findByEventClass(Class<? extends Event> eventClass);

    Optional<RedpandaEventContract<?>> findByWireType(String eventType, int schemaVersion);
}
