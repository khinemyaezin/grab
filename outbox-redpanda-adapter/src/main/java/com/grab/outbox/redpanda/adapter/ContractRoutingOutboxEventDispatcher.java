package com.grab.outbox.redpanda.adapter;

import com.grab.framework.domain.Event;
import com.grab.framework.outbox.OutboxEventDispatcher;

import java.util.Objects;
import java.util.Optional;

public final class ContractRoutingOutboxEventDispatcher implements OutboxEventDispatcher {

    private final RedpandaOutboxEventDispatcher redpandaDispatcher;
    private final RedpandaEventContractRegistry contractRegistry;
    private final OutboxEventDispatcher fallbackDispatcher;

    public ContractRoutingOutboxEventDispatcher(
            RedpandaOutboxEventDispatcher redpandaDispatcher,
            RedpandaEventContractRegistry contractRegistry,
            OutboxEventDispatcher fallbackDispatcher
    ) {
        this.redpandaDispatcher = Objects.requireNonNull(redpandaDispatcher, "redpandaDispatcher is required");
        this.contractRegistry = Objects.requireNonNull(contractRegistry, "contractRegistry is required");
        this.fallbackDispatcher = Objects.requireNonNull(fallbackDispatcher, "fallbackDispatcher is required");
    }

    @Override
    public void dispatch(Event event) {
        Objects.requireNonNull(event, "event is required");
        Class<? extends Event> eventClass = event.getClass();
        Optional<RedpandaEventContract<?>> match = contractRegistry.findByEventClass(eventClass);
        if (match.isPresent()) {
            redpandaDispatcher.dispatch(event);
            return;
        }
        fallbackDispatcher.dispatch(event);
    }
}
