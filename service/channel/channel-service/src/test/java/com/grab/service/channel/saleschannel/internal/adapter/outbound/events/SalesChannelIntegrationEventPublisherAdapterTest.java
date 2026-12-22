package com.grab.service.channel.saleschannel.internal.adapter.outbound.events;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.service.channel.saleschannel.internal.adapter.RegionCurrencyLookup;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelEnabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelEnabledIntegrationEvent;
import com.saleschannel.application.model.read.FindDefaultSalesChannelRegionQuery;
import com.saleschannel.domain.event.SalesChannelCreatedEvent;
import com.saleschannel.domain.event.SalesChannelEnabledEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SalesChannelIntegrationEventPublisherAdapterTest {

    @Test
    void publishSalesChannelCreated_merchantWebsite_emitsGenericAndWebsiteCreatedEvents() {
        DomainEventProducer outbox = mock(DomainEventProducer.class);
        QueryBus queryBus = mock(QueryBus.class);
        IdGenerator idGenerator = mock(IdGenerator.class);
        RegionCurrencyLookup currencyLookup = mock(RegionCurrencyLookup.class);
        when(idGenerator.convertIdFrom("ch-1")).thenReturn(new CommonId("ch-1"));
        when(queryBus.dispatch(any(FindDefaultSalesChannelRegionQuery.class))).thenReturn(Optional.empty());
        SalesChannelIntegrationEventPublisherAdapter adapter = new SalesChannelIntegrationEventPublisherAdapter(
                outbox, queryBus, idGenerator, currencyLookup
        );
        Instant occurredAt = Instant.parse("2026-12-22T00:00:00Z");

        adapter.publishSalesChannelCreated(new SalesChannelCreatedEvent(
                "ch-1", "Website", "WEBSITE", "SELLER", "mer-1", "ENABLED", occurredAt
        ));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(outbox).produce(eq("SalesChannel"), eq("ch-1"), captor.capture());
        List<Event> produced = captor.getValue();
        assertThat(produced).hasSize(2);
        assertThat(produced.get(0)).isInstanceOf(SalesChannelCreatedIntegrationEvent.class);
        assertThat(produced.get(1)).isEqualTo(
                new MerchantWebsiteChannelCreatedIntegrationEvent("ch-1", "mer-1", occurredAt, 1)
        );
    }

    @Test
    void publishSalesChannelCreated_marketplace_emitsOnlyGenericEvent() {
        DomainEventProducer outbox = mock(DomainEventProducer.class);
        QueryBus queryBus = mock(QueryBus.class);
        IdGenerator idGenerator = mock(IdGenerator.class);
        RegionCurrencyLookup currencyLookup = mock(RegionCurrencyLookup.class);
        when(idGenerator.convertIdFrom("ch-2")).thenReturn(new CommonId("ch-2"));
        when(queryBus.dispatch(any(FindDefaultSalesChannelRegionQuery.class))).thenReturn(Optional.empty());
        SalesChannelIntegrationEventPublisherAdapter adapter = new SalesChannelIntegrationEventPublisherAdapter(
                outbox, queryBus, idGenerator, currencyLookup
        );
        Instant occurredAt = Instant.parse("2026-12-22T00:00:00Z");

        adapter.publishSalesChannelCreated(new SalesChannelCreatedEvent(
                "ch-2", "Marketplace", "MARKETPLACE", "PLATFORM", null, "ENABLED", occurredAt
        ));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(outbox).produce(eq("SalesChannel"), eq("ch-2"), captor.capture());
        List<Event> produced = captor.getValue();
        assertThat(produced).hasSize(1);
        assertThat(produced.getFirst()).isInstanceOf(SalesChannelCreatedIntegrationEvent.class);
    }

    @Test
    void publishSalesChannelEnabled_merchantWebsite_emitsGenericAndWebsiteEnabledEvents() {
        DomainEventProducer outbox = mock(DomainEventProducer.class);
        QueryBus queryBus = mock(QueryBus.class);
        IdGenerator idGenerator = mock(IdGenerator.class);
        RegionCurrencyLookup currencyLookup = mock(RegionCurrencyLookup.class);
        SalesChannelIntegrationEventPublisherAdapter adapter = new SalesChannelIntegrationEventPublisherAdapter(
                outbox, queryBus, idGenerator, currencyLookup
        );
        Instant occurredAt = Instant.parse("2026-12-22T00:00:00Z");

        adapter.publishSalesChannelEnabled(new SalesChannelEnabledEvent(
                "ch-1", "WEBSITE", "mer-1", occurredAt
        ));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(outbox).produce(eq("SalesChannel"), eq("ch-1"), captor.capture());
        List<Event> produced = captor.getValue();
        assertThat(produced).hasSize(2);
        assertThat(produced.get(0)).isInstanceOf(SalesChannelEnabledIntegrationEvent.class);
        assertThat(produced.get(1)).isEqualTo(
                new MerchantWebsiteChannelEnabledIntegrationEvent("ch-1", "mer-1", occurredAt, 1)
        );
    }
}
