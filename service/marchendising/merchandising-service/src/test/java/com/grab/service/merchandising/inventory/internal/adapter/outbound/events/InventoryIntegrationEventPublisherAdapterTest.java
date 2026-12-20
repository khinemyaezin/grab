package com.grab.service.merchandising.inventory.internal.adapter.outbound.events;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.impl.CommonId;
import com.grab.service.contract.event.merchandising.inventory.LocationDisplayChangedIntegrationEvent;
import com.inventory.domain.enums.LocationType;
import com.inventory.domain.event.LocationCreatedEvent;
import com.inventory.domain.event.LocationUpdatedEvent;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InventoryIntegrationEventPublisherAdapterTest {

    @Test
    void publishesLocationDisplayChangedEventsOnCreateAndUpdate() {
        List<Event> produced = new ArrayList<>();
        List<String> aggregateIds = new ArrayList<>();
        DomainEventProducer outbox = (aggregateType, aggregateId, events) -> {
            assertThat(aggregateType).isEqualTo("InventoryLocation");
            aggregateIds.add(aggregateId);
            produced.addAll(events);
        };
        InventoryIntegrationEventPublisherAdapter adapter = new InventoryIntegrationEventPublisherAdapter(outbox);
        LocalDateTime createdAt = LocalDateTime.of(2026, 12, 5, 10, 0);
        LocalDateTime updatedAt = LocalDateTime.of(2026, 12, 5, 11, 0);

        adapter.publishLocationCreated(new LocationCreatedEvent(
                new CommonId("loc-1"),
                new CommonId("merchant-1"),
                "WH-01",
                "North Warehouse",
                LocationType.WAREHOUSE,
                createdAt
        ));
        adapter.publishLocationUpdated(new LocationUpdatedEvent(
                new CommonId("loc-1"),
                "WH-01-RENAMED",
                "North Fulfillment Center",
                LocationType.WAREHOUSE,
                updatedAt
        ));

        assertThat(aggregateIds).containsExactly("loc-1", "loc-1");
        assertThat(produced).containsExactly(
                new LocationDisplayChangedIntegrationEvent(
                        "loc-1",
                        "North Warehouse",
                        "WH-01",
                        createdAt.toInstant(ZoneOffset.UTC),
                        1
                ),
                new LocationDisplayChangedIntegrationEvent(
                        "loc-1",
                        "North Fulfillment Center",
                        "WH-01-RENAMED",
                        updatedAt.toInstant(ZoneOffset.UTC),
                        1
                )
        );
    }
}
