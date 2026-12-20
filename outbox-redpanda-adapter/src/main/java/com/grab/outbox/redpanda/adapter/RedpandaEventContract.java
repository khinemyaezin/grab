package com.grab.outbox.redpanda.adapter;

import com.grab.framework.domain.Event;

import java.util.Objects;
import java.util.function.Function;

public record RedpandaEventContract<E extends Event>(
        String eventType,
        int schemaVersion,
        Class<E> eventClass,
        Function<E, String> partitionKeyExtractor
) {

    public RedpandaEventContract {
        Objects.requireNonNull(eventType, "eventType is required");
        if (eventType.isBlank()) {
            throw new IllegalArgumentException("eventType must not be blank");
        }
        if (schemaVersion < 1) {
            throw new IllegalArgumentException("schemaVersion must be positive");
        }
        Objects.requireNonNull(eventClass, "eventClass is required");
        eventType = eventType.trim();
        if (partitionKeyExtractor == null) {
            partitionKeyExtractor = event -> null;
        }
    }

    public static <E extends Event> RedpandaEventContract<E> of(
            String eventType,
            int schemaVersion,
            Class<E> eventClass
    ) {
        return new RedpandaEventContract<>(eventType, schemaVersion, eventClass, event -> null);
    }

    public static <E extends Event> RedpandaEventContract<E> of(
            String eventType,
            int schemaVersion,
            Class<E> eventClass,
            Function<E, String> partitionKeyExtractor
    ) {
        return new RedpandaEventContract<>(eventType, schemaVersion, eventClass, partitionKeyExtractor);
    }

    public String extractPartitionKey(Event event) {
        E typedEvent = eventClass.cast(event);
        String extracted = partitionKeyExtractor.apply(typedEvent);
        if (extracted == null || extracted.isBlank()) {
            return null;
        }
        return extracted.trim();
    }
}
