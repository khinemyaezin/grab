package com.grab.service.channel.saleschannel.internal.adapter.outbound.events;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.channel.saleschannel.internal.adapter.RegionCurrencyLookup;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.MerchantWebsiteChannelEnabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelCreatedIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelDisabledIntegrationEvent;
import com.grab.service.contract.event.channel.saleschannel.SalesChannelEnabledIntegrationEvent;
import com.saleschannel.application.model.read.FindDefaultSalesChannelRegionQuery;
import com.saleschannel.application.port.outbound.SalesChannelIntegrationEventPublisher;
import com.saleschannel.domain.event.SalesChannelCreatedEvent;
import com.saleschannel.domain.event.SalesChannelDisabledEvent;
import com.saleschannel.domain.event.SalesChannelEnabledEvent;
import com.saleschannel.domain.policy.SalesChannelWebsitePolicy;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class SalesChannelIntegrationEventPublisherAdapter implements SalesChannelIntegrationEventPublisher {
    private static final int EVENT_VERSION = 1;

    private final DomainEventProducer outbox;
    private final QueryBus queryBus;
    private final IdGenerator idGenerator;
    private final RegionCurrencyLookup regionCurrencyLookup;
    private final SalesChannelWebsitePolicy websitePolicy;

    public SalesChannelIntegrationEventPublisherAdapter(
            @Qualifier("salesChannelDomainEventProducer") DomainEventProducer outbox,
            @Qualifier("channelQueryBus") QueryBus queryBus,
            IdGenerator idGenerator,
            RegionCurrencyLookup regionCurrencyLookup
    ) {
        this.outbox = outbox;
        this.queryBus = queryBus;
        this.idGenerator = idGenerator;
        this.regionCurrencyLookup = regionCurrencyLookup;
        this.websitePolicy = new SalesChannelWebsitePolicy();
    }

    @Override
    @EventListener
    public void publishSalesChannelCreated(SalesChannelCreatedEvent event) {
        String salesChannelId = event.salesChannelId();
        Id channelId = idGenerator.convertIdFrom(salesChannelId);
        FindDefaultSalesChannelRegionQuery defaultRegionQuery = new FindDefaultSalesChannelRegionQuery(channelId);
        Optional<Id> defaultRegionOpt = queryBus.dispatch(defaultRegionQuery);
        String defaultRegionId = null;
        String defaultCurrencyCode = null;
        if (defaultRegionOpt != null && defaultRegionOpt.isPresent()) {
            Id regionId = defaultRegionOpt.get();
            defaultRegionId = regionId.getValue();
            Optional<String> currencyOpt = regionCurrencyLookup.findCurrencyCode(defaultRegionId);
            defaultCurrencyCode = currencyOpt.orElse(null);
        }
        String type = event.type();
        String merchantId = event.merchantId();
        Instant occurredAt = event.occurredAt();
        SalesChannelCreatedIntegrationEvent integrationEvent = new SalesChannelCreatedIntegrationEvent(
                salesChannelId,
                event.name(),
                type,
                event.owner(),
                merchantId,
                event.status(),
                defaultRegionId,
                defaultCurrencyCode,
                occurredAt,
                EVENT_VERSION
        );
        List<Event> events = new ArrayList<>();
        events.add(integrationEvent);
        if (websitePolicy.isMerchantWebsite(type, merchantId)) {
            MerchantWebsiteChannelCreatedIntegrationEvent websiteEvent =
                    new MerchantWebsiteChannelCreatedIntegrationEvent(
                            salesChannelId,
                            merchantId,
                            occurredAt,
                            EVENT_VERSION
                    );
            events.add(websiteEvent);
        }
        List<Event> immutableEvents = List.copyOf(events);
        outbox.produce("SalesChannel", salesChannelId, immutableEvents);
    }

    @Override
    @EventListener
    public void publishSalesChannelEnabled(SalesChannelEnabledEvent event) {
        String salesChannelId = event.salesChannelId();
        String type = event.type();
        String merchantId = event.merchantId();
        Instant occurredAt = event.occurredAt();
        SalesChannelEnabledIntegrationEvent integrationEvent = new SalesChannelEnabledIntegrationEvent(
                salesChannelId,
                type,
                merchantId,
                occurredAt,
                EVENT_VERSION
        );
        List<Event> events = new ArrayList<>();
        events.add(integrationEvent);
        if (websitePolicy.isMerchantWebsite(type, merchantId)) {
            MerchantWebsiteChannelEnabledIntegrationEvent websiteEvent =
                    new MerchantWebsiteChannelEnabledIntegrationEvent(
                            salesChannelId,
                            merchantId,
                            occurredAt,
                            EVENT_VERSION
                    );
            events.add(websiteEvent);
        }
        List<Event> immutableEvents = List.copyOf(events);
        outbox.produce("SalesChannel", salesChannelId, immutableEvents);
    }

    @Override
    @EventListener
    public void publishSalesChannelDisabled(SalesChannelDisabledEvent event) {
        String salesChannelId = event.salesChannelId();
        SalesChannelDisabledIntegrationEvent integrationEvent = new SalesChannelDisabledIntegrationEvent(
                salesChannelId,
                event.type(),
                event.merchantId(),
                event.occurredAt(),
                EVENT_VERSION
        );
        List<Event> events = List.of(integrationEvent);
        outbox.produce("SalesChannel", salesChannelId, events);
    }
}
