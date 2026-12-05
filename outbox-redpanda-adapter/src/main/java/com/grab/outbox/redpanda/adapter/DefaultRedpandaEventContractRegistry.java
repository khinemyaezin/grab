package com.grab.outbox.redpanda.adapter;

import com.grab.framework.domain.Event;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public final class DefaultRedpandaEventContractRegistry implements RedpandaEventContractRegistry {

    private final Map<Class<? extends Event>, RedpandaEventContract<?>> contractsByClass;
    private final Map<WireTypeKey, RedpandaEventContract<?>> contractsByWireType;

    public DefaultRedpandaEventContractRegistry(Collection<RedpandaEventContract<?>> contracts) {
        Objects.requireNonNull(contracts, "contracts are required");
        Map<Class<? extends Event>, RedpandaEventContract<?>> byClass = new HashMap<>();
        Map<WireTypeKey, RedpandaEventContract<?>> byWireType = new HashMap<>();
        for (RedpandaEventContract<?> contract : contracts) {
            Objects.requireNonNull(contract, "contract entry must not be null");
            Class<? extends Event> eventClass = contract.eventClass();
            RedpandaEventContract<?> previousByClass = byClass.putIfAbsent(eventClass, contract);
            if (previousByClass != null) {
                String className = eventClass.getName();
                throw new IllegalArgumentException("Duplicate Redpanda contract for event class: " + className);
            }
            String eventType = contract.eventType();
            int schemaVersion = contract.schemaVersion();
            WireTypeKey wireKey = new WireTypeKey(eventType, schemaVersion);
            RedpandaEventContract<?> previousByWire = byWireType.putIfAbsent(wireKey, contract);
            if (previousByWire != null) {
                throw new IllegalArgumentException(
                        "Duplicate Redpanda contract for eventType=" + eventType + " schemaVersion=" + schemaVersion
                );
            }
        }
        this.contractsByClass = Map.copyOf(byClass);
        this.contractsByWireType = Map.copyOf(byWireType);
    }

    public static DefaultRedpandaEventContractRegistry empty() {
        return new DefaultRedpandaEventContractRegistry(List.of());
    }

    @Override
    public Optional<RedpandaEventContract<?>> findByEventClass(Class<? extends Event> eventClass) {
        if (eventClass == null) {
            return Optional.empty();
        }
        RedpandaEventContract<?> contract = contractsByClass.get(eventClass);
        return Optional.ofNullable(contract);
    }

    @Override
    public Optional<RedpandaEventContract<?>> findByWireType(String eventType, int schemaVersion) {
        if (eventType == null || eventType.isBlank() || schemaVersion < 1) {
            return Optional.empty();
        }
        String normalizedType = eventType.trim();
        WireTypeKey wireKey = new WireTypeKey(normalizedType, schemaVersion);
        RedpandaEventContract<?> contract = contractsByWireType.get(wireKey);
        return Optional.ofNullable(contract);
    }

    private record WireTypeKey(String eventType, int schemaVersion) {
    }
}
