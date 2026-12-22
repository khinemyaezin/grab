package com.grab.service.account.merchant.internal.adapter.outbound.event;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.IdGenerator;
import com.grab.service.contract.event.account.merchant.C2cSellerApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontActivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontCreatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontDeactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontStatusChangedIntegrationEvent;
import com.merchant.domain.event.MerchantApprovedEvent;
import com.merchant.domain.event.StorefrontCreatedEvent;
import com.merchant.domain.event.StorefrontStatusChangedEvent;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class MerchantLifecycleEventPublisherTest {

    @Test
    void approved_thirdPartyMerchant_publishesOnlyMerchantApprovedIntegrationEvent() {
        DomainEventProducer outbox = mock(DomainEventProducer.class);
        QueryBus queries = mock(QueryBus.class);
        IdGenerator ids = mock(IdGenerator.class);
        MerchantLifecycleEventPublisher publisher = new MerchantLifecycleEventPublisher(outbox, queries, ids);
        Instant occurredAt = Instant.parse("2026-12-21T00:00:00Z");
        MerchantApprovedEvent event = new MerchantApprovedEvent(
                "mer-1",
                "THIRD_PARTY",
                "Urban Wear",
                "user-1",
                "ACTIVE",
                "user-1",
                2L,
                occurredAt,
                "SG",
                null,
                null,
                null,
                null,
                null,
                null
        );

        publisher.approved(event);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(outbox).produce(eq("MerchantAccount"), eq("mer-1"), captor.capture());
        List<Event> produced = captor.getValue();
        assertThat(produced).hasSize(1);
        MerchantApprovedIntegrationEvent integration = (MerchantApprovedIntegrationEvent) produced.getFirst();
        assertThat(integration.merchantId()).isEqualTo("mer-1");
        assertThat(integration.merchantType()).isEqualTo("THIRD_PARTY");
        assertThat(integration.primaryMarketCountryCode()).isEqualTo("SG");
        assertThat(integration.occurredAt()).isEqualTo(occurredAt);
        assertThat(integration.version()).isEqualTo(2);
    }

    @Test
    void approved_c2cSeller_publishesMerchantApprovedAndC2cSellerApprovedIntegrationEvents() {
        DomainEventProducer outbox = mock(DomainEventProducer.class);
        QueryBus queries = mock(QueryBus.class);
        IdGenerator ids = mock(IdGenerator.class);
        MerchantLifecycleEventPublisher publisher = new MerchantLifecycleEventPublisher(outbox, queries, ids);
        Instant occurredAt = Instant.parse("2026-12-22T00:00:00Z");
        MerchantApprovedEvent event = new MerchantApprovedEvent(
                "mer-2",
                "C2C_SELLER",
                "Alice Shop",
                "user-2",
                "ACTIVE",
                "admin-1",
                3L,
                occurredAt,
                "MM",
                "12 Pyay Rd",
                null,
                "Yangon",
                "Yangon",
                "11041",
                null
        );

        publisher.approved(event);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(outbox).produce(eq("MerchantAccount"), eq("mer-2"), captor.capture());
        List<Event> produced = captor.getValue();
        assertThat(produced).hasSize(2);
        assertThat(produced.get(0)).isInstanceOf(MerchantApprovedIntegrationEvent.class);
        assertThat(produced.get(1)).isInstanceOf(C2cSellerApprovedIntegrationEvent.class);
        C2cSellerApprovedIntegrationEvent c2c = (C2cSellerApprovedIntegrationEvent) produced.get(1);
        assertThat(c2c.merchantId()).isEqualTo("mer-2");
        assertThat(c2c.addressLine1()).isEqualTo("12 Pyay Rd");
        assertThat(c2c.addressCountryCode()).isEqualTo("MM");
    }

    @Test
    void storefrontCreated_activeStatus_publishesStorefrontCreatedAndStorefrontActivated() {
        DomainEventProducer outbox = mock(DomainEventProducer.class);
        QueryBus queries = mock(QueryBus.class);
        IdGenerator ids = mock(IdGenerator.class);
        MerchantLifecycleEventPublisher publisher = new MerchantLifecycleEventPublisher(outbox, queries, ids);
        Instant occurredAt = Instant.parse("2026-12-22T00:00:00Z");
        StorefrontCreatedEvent event = new StorefrontCreatedEvent(
                "sf-1",
                "mer-1",
                "Alice Shop",
                "alice-shop",
                "ACTIVE",
                1L,
                occurredAt
        );

        publisher.storefrontCreated(event);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(outbox).produce(eq("Storefront"), eq("sf-1"), captor.capture());
        List<Event> produced = captor.getValue();
        assertThat(produced).hasSize(2);
        assertThat(produced.get(0)).isInstanceOf(StorefrontCreatedIntegrationEvent.class);
        assertThat(produced.get(1)).isEqualTo(new StorefrontActivatedIntegrationEvent("sf-1", "mer-1", occurredAt, 1));
    }

    @Test
    void storefrontStatus_suspendedStatus_publishesStorefrontStatusChangedAndStorefrontDeactivated() {
        DomainEventProducer outbox = mock(DomainEventProducer.class);
        QueryBus queries = mock(QueryBus.class);
        IdGenerator ids = mock(IdGenerator.class);
        MerchantLifecycleEventPublisher publisher = new MerchantLifecycleEventPublisher(outbox, queries, ids);
        Instant occurredAt = Instant.parse("2026-12-22T00:00:00Z");
        StorefrontStatusChangedEvent event = new StorefrontStatusChangedEvent(
                "sf-1",
                "mer-1",
                "alice-shop",
                "ACTIVE",
                "SUSPENDED",
                2L,
                occurredAt
        );

        publisher.storefrontStatus(event);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<Event>> captor = ArgumentCaptor.forClass(List.class);
        verify(outbox).produce(eq("Storefront"), eq("sf-1"), captor.capture());
        List<Event> produced = captor.getValue();
        assertThat(produced).hasSize(2);
        assertThat(produced.get(0)).isInstanceOf(StorefrontStatusChangedIntegrationEvent.class);
        assertThat(produced.get(1)).isEqualTo(new StorefrontDeactivatedIntegrationEvent("sf-1", "mer-1", occurredAt, 1));
    }
}
