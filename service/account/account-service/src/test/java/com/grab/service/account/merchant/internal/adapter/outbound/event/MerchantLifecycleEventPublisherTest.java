package com.grab.service.account.merchant.internal.adapter.outbound.event;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.IdGenerator;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.merchant.domain.event.MerchantApprovedEvent;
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
    void approved_publishesMerchantApprovedIntegrationEventToOutbox() {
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
}
