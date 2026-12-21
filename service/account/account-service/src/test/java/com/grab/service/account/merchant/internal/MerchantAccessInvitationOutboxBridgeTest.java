package com.grab.service.account.merchant.internal;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.grab.framework.id.impl.UuidGenerator;
import com.grab.framework.inbox.ProcessedEventRepository;
import com.grab.framework.outbox.JsonOutboxEventSerializer;
import com.grab.framework.outbox.OutboxDeliveryContext;
import com.grab.framework.outbox.OutboxDispatchMetadata;
import com.grab.framework.outbox.SerializedEvent;
import com.grab.service.account.identity.internal.adapter.outbound.event.IdentityAccessInvitationEventPublisher;
import com.grab.service.account.merchant.internal.adapter.inbound.event.MerchantAccessInvitationListener;
import com.grab.service.contract.event.account.identity.AccessInvitationAcceptedIntegrationEvent;
import com.grab.service.contract.event.account.identity.AccessInvitationRequestedIntegrationEvent;
import com.identity.domain.enums.InvitationStatus;
import com.identity.domain.event.AccessInvitationChangedEvent;
import com.merchant.application.model.write.ActivateMerchantMemberFromInvitationCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class MerchantAccessInvitationOutboxBridgeTest {

    private final IdGenerator idGenerator = new UuidGenerator();

    @Test
    void publisherProducesOutboxIntegrationEventsForRequestedAndAcceptedInvitations() {
        List<Event> producedEvents = new ArrayList<>();
        DomainEventProducer outboxProducer = (aggregateType, aggregateId, events) -> {
            assertThat(aggregateType).isEqualTo("AccessInvitation");
            if (events != null) {
                producedEvents.addAll(events);
            }
        };
        IdentityAccessInvitationEventPublisher publisher = new IdentityAccessInvitationEventPublisher(outboxProducer);

        CommonId invitationId = new CommonId(UUID.randomUUID().toString());
        CommonId invitedBy = new CommonId(UUID.randomUUID().toString());
        CommonId acceptedBy = new CommonId(UUID.randomUUID().toString());
        Instant now = Instant.parse("2026-12-16T13:02:02Z");

        publisher.onAccessInvitationChanged(new AccessInvitationChangedEvent(
                invitationId, "c@c.com", "MERCHANT_ADMIN", "merchant", "m-1",
                invitedBy, null, null, InvitationStatus.PENDING, now));
        assertThat(producedEvents).hasSize(1);
        AccessInvitationRequestedIntegrationEvent initialRequest =
                (AccessInvitationRequestedIntegrationEvent) producedEvents.getFirst();
        assertThat(initialRequest.resent()).isFalse();
        assertThat(initialRequest.inviteeEmail()).isEqualTo("c@c.com");
        producedEvents.clear();

        publisher.onAccessInvitationChanged(new AccessInvitationChangedEvent(
                invitationId, "c@c.com", "MERCHANT_ADMIN", "merchant", "m-1",
                invitedBy, null, InvitationStatus.PENDING, InvitationStatus.PENDING, now));
        assertThat(producedEvents).hasSize(1);
        AccessInvitationRequestedIntegrationEvent resendRequest =
                (AccessInvitationRequestedIntegrationEvent) producedEvents.getFirst();
        assertThat(resendRequest.resent()).isTrue();
        producedEvents.clear();

        publisher.onAccessInvitationChanged(new AccessInvitationChangedEvent(
                invitationId, "c@c.com", "MERCHANT_ADMIN", "merchant", "m-1",
                invitedBy, null, InvitationStatus.PENDING, InvitationStatus.DECLINED, now));
        assertThat(producedEvents).isEmpty();

        publisher.onAccessInvitationChanged(new AccessInvitationChangedEvent(
                invitationId, "c@c.com", "MERCHANT_ADMIN", "merchant", "m-1",
                invitedBy, acceptedBy, InvitationStatus.PENDING, InvitationStatus.ACCEPTED, now));

        assertThat(producedEvents).hasSize(1);
        AccessInvitationAcceptedIntegrationEvent integration =
                assertInstanceOfIntegrationEvent(producedEvents.getFirst());
        assertThat(integration.invitationId()).isEqualTo(invitationId.getValue());
        assertThat(integration.inviteeEmail()).isEqualTo("c@c.com");
        assertThat(integration.roleCode()).isEqualTo("MERCHANT_ADMIN");
        assertThat(integration.scopeKey()).isEqualTo("merchant");
        assertThat(integration.scopeId()).isEqualTo("m-1");
        assertThat(integration.invitedBy()).isEqualTo(invitedBy.getValue());
        assertThat(integration.acceptedBy()).isEqualTo(acceptedBy.getValue());
        assertThat(integration.occurredAt()).isEqualTo(now);
        assertThat(integration.version()).isEqualTo(1);

        JsonOutboxEventSerializer serializer = new JsonOutboxEventSerializer();
        SerializedEvent serialized = serializer.serialize(integration);
        Event deserialized = serializer.deserialize(serialized);
        assertThat(deserialized).isEqualTo(integration);
        SerializedEvent serializedRequest = serializer.serialize(resendRequest);
        Event deserializedRequest = serializer.deserialize(serializedRequest);
        assertThat(deserializedRequest).isEqualTo(resendRequest);
    }

    @Test
    void listenerActivatesMerchantMemberOncePerOutboxDeliveryAndRequiresNewTransaction() {
        CommandBus commandBus = mock(CommandBus.class);
        List<Integer> propagations = new ArrayList<>();
        PlatformTransactionManager txManager = new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) {
                propagations.add(definition.getPropagationBehavior());
                return new SimpleTransactionStatus();
            }

            @Override
            public void commit(TransactionStatus status) {
            }

            @Override
            public void rollback(TransactionStatus status) {
            }
        };
        Set<String> seen = new HashSet<>();
        ProcessedEventRepository processedEvents = new ProcessedEventRepository() {
            @Override
            public boolean markProcessed(String consumer, UUID eventId) {
                return seen.add(consumer + "::" + eventId);
            }

            @Override
            public int deleteProcessedBefore(Instant cutoff, int limit) {
                return 0;
            }
        };

        MerchantAccessInvitationListener listener =
                new MerchantAccessInvitationListener(commandBus, idGenerator, txManager, processedEvents);

        String invitationId = UUID.randomUUID().toString();
        String merchantId = UUID.randomUUID().toString();
        String userId = UUID.randomUUID().toString();
        String invitedBy = UUID.randomUUID().toString();
        Instant now = Instant.parse("2026-12-16T13:02:02Z");

        AccessInvitationAcceptedIntegrationEvent nonMerchant = new AccessInvitationAcceptedIntegrationEvent(
                invitationId, "c@c.com", "PLATFORM_ADMIN", "platform", "p-1", invitedBy, userId, now, 1);
        listener.onAccessInvitationAccepted(nonMerchant);
        verifyNoInteractions(commandBus);

        AccessInvitationAcceptedIntegrationEvent merchantEvent = new AccessInvitationAcceptedIntegrationEvent(
                invitationId, "c@c.com", "MERCHANT_ADMIN", MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
                merchantId, invitedBy, userId, now, 1);
        UUID eventId = UUID.randomUUID();
        OutboxDispatchMetadata metadata = new OutboxDispatchMetadata(
                eventId,
                AccessInvitationAcceptedIntegrationEvent.class.getName(),
                "AccessInvitation",
                invitationId,
                1,
                now,
                "{}",
                "{\"contentType\":\"application/json\"}"
        );

        OutboxDeliveryContext.run(metadata, () -> {
            listener.onAccessInvitationAccepted(merchantEvent);
            listener.onAccessInvitationAccepted(merchantEvent);
        });

        verify(commandBus, times(1)).dispatch(any(ActivateMerchantMemberFromInvitationCommand.class));
        assertThat(propagations).containsOnly(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    private static AccessInvitationAcceptedIntegrationEvent assertInstanceOfIntegrationEvent(Event event) {
        assertThat(event).isInstanceOf(AccessInvitationAcceptedIntegrationEvent.class);
        return (AccessInvitationAcceptedIntegrationEvent) event;
    }
}
