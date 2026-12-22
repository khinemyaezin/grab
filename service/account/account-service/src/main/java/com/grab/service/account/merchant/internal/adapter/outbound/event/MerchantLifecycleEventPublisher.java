package com.grab.service.account.merchant.internal.adapter.outbound.event;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.service.contract.event.account.merchant.C2cSellerApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantApplicationStartedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantApprovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantClosedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantMemberRemovedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantMemberRoleChangedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantProfileUpdatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantReactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.MerchantSuspendedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontActivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontBrandingUpdatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontCreatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontDeactivatedIntegrationEvent;
import com.grab.service.contract.event.account.merchant.StorefrontStatusChangedIntegrationEvent;
import com.merchant.application.model.read.GetMerchantQuery;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.enums.StorefrontStatus;
import com.merchant.domain.event.MerchantApplicationStartedEvent;
import com.merchant.domain.event.MerchantApprovedEvent;
import com.merchant.domain.event.MerchantClosedEvent;
import com.merchant.domain.event.MerchantLifecycleEvent;
import com.merchant.domain.event.MerchantMemberRemovedEvent;
import com.merchant.domain.event.MerchantMemberRoleChangedEvent;
import com.merchant.domain.event.MerchantProfileUpdatedEvent;
import com.merchant.domain.event.MerchantReactivatedEvent;
import com.merchant.domain.event.MerchantSuspendedEvent;
import com.merchant.domain.event.StorefrontBrandingUpdatedEvent;
import com.merchant.domain.event.StorefrontCreatedEvent;
import com.merchant.domain.event.StorefrontStatusChangedEvent;
import com.merchant.domain.valueobject.StorefrontBranding;
import com.merchant.domain.valueobject.StorefrontMediaKey;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Component
public class MerchantLifecycleEventPublisher {
    private final DomainEventProducer outbox;
    private final QueryBus queries;
    private final IdGenerator ids;

    public MerchantLifecycleEventPublisher(@Qualifier("merchantDomainEventProducer") DomainEventProducer outbox,
                                           @Qualifier("accountQueryBus") QueryBus queries, IdGenerator ids) {
        this.outbox = outbox;
        this.queries = queries;
        this.ids = ids;
    }

    @EventListener
    public void approved(MerchantApprovedEvent event) {
        String merchantId = event.merchantId();
        String merchantType = event.merchantType();
        String primaryMarketCountryCode = event.primaryMarketCountryCode();
        Instant occurredAt = event.occurredAt();
        int version = Math.toIntExact(event.aggregateVersion());
        MerchantApprovedIntegrationEvent integration = new MerchantApprovedIntegrationEvent(
                merchantId,
                merchantType,
                primaryMarketCountryCode,
                occurredAt,
                version
        );
        List<Event> events = new ArrayList<>();
        events.add(integration);
        Optional<MerchantType> parsedType = MerchantType.fromCode(merchantType);
        boolean requiresHomeDispatch = parsedType.map(MerchantType::requiresHomeDispatch).orElse(false);
        if (requiresHomeDispatch) {
            String resolvedCountry = resolveCountryCode(event.addressCountryCode(), primaryMarketCountryCode);
            C2cSellerApprovedIntegrationEvent c2cEvent = new C2cSellerApprovedIntegrationEvent(
                    merchantId,
                    event.addressLine1(),
                    event.addressLine2(),
                    event.addressCity(),
                    event.addressRegion(),
                    event.addressPostalCode(),
                    resolvedCountry,
                    occurredAt,
                    version
            );
            events.add(c2cEvent);
        }
        List<Event> immutableEvents = List.copyOf(events);
        outbox.produce("MerchantAccount", merchantId, immutableEvents);
    }

    @EventListener
    public void suspended(MerchantSuspendedEvent event) {
        String type = merchantType(event);
        MerchantSuspendedIntegrationEvent integration = new MerchantSuspendedIntegrationEvent(
                event.merchantId(), event.applicantUserId(), event.merchantName(), type, event.status(),
                event.occurredAt(), 1);
        outbox.produce("MerchantAccount", event.merchantId(), List.of(integration));
    }

    @EventListener
    public void closed(MerchantClosedEvent event) {
        String type = merchantType(event);
        MerchantClosedIntegrationEvent integration = new MerchantClosedIntegrationEvent(
                event.merchantId(), event.applicantUserId(), event.merchantName(), type, event.status(),
                event.occurredAt(), 1);
        outbox.produce("MerchantAccount", event.merchantId(), List.of(integration));
    }

    @EventListener
    public void reactivated(MerchantReactivatedEvent event) {
        String type = merchantType(event);
        MerchantReactivatedIntegrationEvent integration = new MerchantReactivatedIntegrationEvent(
                event.merchantId(), event.applicantUserId(), event.merchantName(), type, event.status(),
                event.occurredAt(), 1);
        outbox.produce("MerchantAccount", event.merchantId(), List.of(integration));
    }

    @EventListener
    public void applicationStarted(MerchantApplicationStartedEvent event) {
        String merchantId = event.merchantId();
        String merchantName = event.merchantName();
        long aggregateVersion = event.aggregateVersion();
        MerchantApplicationStartedIntegrationEvent integration = new MerchantApplicationStartedIntegrationEvent(
                merchantId,
                merchantName,
                aggregateVersion,
                event.occurredAt()
        );
        outbox.produce("MerchantAccount", merchantId, List.of(integration));
    }

    @EventListener
    public void profileUpdated(MerchantProfileUpdatedEvent event) {
        String merchantId = event.merchantId();
        String merchantName = event.merchantName();
        long aggregateVersion = event.aggregateVersion();
        MerchantProfileUpdatedIntegrationEvent integration = new MerchantProfileUpdatedIntegrationEvent(
                merchantId,
                merchantName,
                aggregateVersion,
                event.occurredAt()
        );
        outbox.produce("MerchantAccount", merchantId, List.of(integration));
    }

    @EventListener
    public void storefrontCreated(StorefrontCreatedEvent event) {
        String storefrontId = event.storefrontId();
        String merchantId = event.merchantId();
        String status = event.status();
        Instant occurredAt = event.occurredAt();
        int version = Math.toIntExact(event.aggregateVersion());
        StorefrontCreatedIntegrationEvent integration = new StorefrontCreatedIntegrationEvent(
                storefrontId,
                merchantId,
                event.name(),
                event.slug(),
                status,
                occurredAt,
                version
        );
        List<Event> events = new ArrayList<>();
        events.add(integration);
        Optional<StorefrontStatus> parsedStatus = StorefrontStatus.fromCode(status);
        boolean active = parsedStatus.map(StorefrontStatus::isActive).orElse(false);
        if (active) {
            StorefrontActivatedIntegrationEvent activated = new StorefrontActivatedIntegrationEvent(
                    storefrontId,
                    merchantId,
                    occurredAt,
                    version
            );
            events.add(activated);
        }
        List<Event> immutableEvents = List.copyOf(events);
        outbox.produce("Storefront", storefrontId, immutableEvents);
    }

    @EventListener
    public void storefrontBrandingUpdated(StorefrontBrandingUpdatedEvent event) {
        String storefrontId = event.storefrontId().getValue();
        StorefrontBranding branding = event.branding();
        List<String> replacedMediaKeys = event.replacedMediaKeys().stream()
                .map(StorefrontMediaKey::value)
                .toList();
        StorefrontBrandingUpdatedIntegrationEvent integration = new StorefrontBrandingUpdatedIntegrationEvent(
                storefrontId,
                event.merchantId().getValue(),
                event.previousName().value(),
                event.name().value(),
                event.previousSlug().value(),
                event.slug().value(),
                branding.bioValue(),
                branding.logoUrlValue(),
                branding.bannerUrlValue(),
                replacedMediaKeys,
                event.aggregateVersion(),
                event.occurredAt()
        );
        outbox.produce("Storefront", storefrontId, List.of(integration));
    }

    @EventListener
    public void storefrontStatus(StorefrontStatusChangedEvent event) {
        String storefrontId = event.storefrontId();
        String merchantId = event.merchantId();
        String status = event.status();
        Instant occurredAt = event.occurredAt();
        StorefrontStatusChangedIntegrationEvent integration = new StorefrontStatusChangedIntegrationEvent(
                storefrontId, merchantId, event.slug(), event.previousStatus(), status,
                occurredAt, 1);
        List<Event> events = new ArrayList<>();
        events.add(integration);
        Optional<StorefrontStatus> parsedStatus = StorefrontStatus.fromCode(status);
        boolean active = parsedStatus.map(StorefrontStatus::isActive).orElse(false);
        if (active) {
            StorefrontActivatedIntegrationEvent activated = new StorefrontActivatedIntegrationEvent(
                    storefrontId,
                    merchantId,
                    occurredAt,
                    1
            );
            events.add(activated);
        }
        boolean deactivated = parsedStatus.map(StorefrontStatus::isDeactivated).orElse(false);
        if (deactivated) {
            StorefrontDeactivatedIntegrationEvent deactivatedEvent = new StorefrontDeactivatedIntegrationEvent(
                    storefrontId,
                    merchantId,
                    occurredAt,
                    1
            );
            events.add(deactivatedEvent);
        }
        List<Event> immutableEvents = List.copyOf(events);
        outbox.produce("Storefront", storefrontId, immutableEvents);
    }

    @EventListener
    public void memberRoleChanged(MerchantMemberRoleChangedEvent event) {
        String memberId = event.memberId();
        String merchantId = event.merchantId();
        int version = Math.toIntExact(event.aggregateVersion());
        MerchantMemberRoleChangedIntegrationEvent integration = new MerchantMemberRoleChangedIntegrationEvent(
                memberId,
                merchantId,
                event.userId(),
                event.previousRole(),
                event.newRole(),
                event.occurredAt(),
                version
        );
        List<Event> events = List.of(integration);
        outbox.produce("MerchantMember", memberId, events);
    }

    @EventListener
    public void memberRemoved(MerchantMemberRemovedEvent event) {
        String memberId = event.memberId();
        String merchantId = event.merchantId();
        int version = Math.toIntExact(event.aggregateVersion());
        MerchantMemberRemovedIntegrationEvent integration = new MerchantMemberRemovedIntegrationEvent(
                memberId,
                merchantId,
                event.userId(),
                event.role(),
                event.occurredAt(),
                version
        );
        List<Event> events = List.of(integration);
        outbox.produce("MerchantMember", memberId, events);
    }

    private String resolveCountryCode(String addressCountry, String primaryMarketCountryCode) {
        if (addressCountry != null && !addressCountry.isBlank()) {
            return addressCountry;
        }
        return primaryMarketCountryCode;
    }

    private String merchantType(MerchantLifecycleEvent event) {
        Id merchant = ids.convertIdFrom(event.merchantId());
        Id actor = ids.convertIdFrom(event.applicantUserId());
        GetMerchantQuery query = new GetMerchantQuery(merchant, actor, true, false);
        MerchantAccountResult result = queries.dispatch(query);
        return result == null ? null : result.type();
    }
}
