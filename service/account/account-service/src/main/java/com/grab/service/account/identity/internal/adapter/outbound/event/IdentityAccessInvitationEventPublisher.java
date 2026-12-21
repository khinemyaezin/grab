package com.grab.service.account.identity.internal.adapter.outbound.event;

import com.grab.framework.domain.Event;
import com.grab.framework.event.DomainEventProducer;
import com.grab.framework.id.Id;
import com.grab.service.contract.event.account.identity.AccessInvitationAcceptedIntegrationEvent;
import com.grab.service.contract.event.account.identity.AccessInvitationRequestedIntegrationEvent;
import com.identity.domain.enums.InvitationStatus;
import com.identity.domain.event.AccessInvitationChangedEvent;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class IdentityAccessInvitationEventPublisher {

    private final DomainEventProducer outbox;

    public IdentityAccessInvitationEventPublisher(
            @Qualifier("identityDomainEventProducer") DomainEventProducer outbox
    ) {
        this.outbox = outbox;
    }

    @EventListener
    public void onAccessInvitationChanged(AccessInvitationChangedEvent event) {
        if (event == null) {
            return;
        }
        Id invitationIdRef = event.invitationId();
        String invitationId = invitationIdRef == null ? null : invitationIdRef.getValue();
        Id invitedByRef = event.invitedBy();
        String invitedBy = invitedByRef == null ? null : invitedByRef.getValue();
        InvitationStatus currentStatus = event.currentStatus();
        if (currentStatus == InvitationStatus.PENDING) {
            boolean resent = event.previousStatus() == InvitationStatus.PENDING;
            AccessInvitationRequestedIntegrationEvent requested = new AccessInvitationRequestedIntegrationEvent(
                    invitationId,
                    event.inviteeEmail(),
                    event.roleCode(),
                    event.scopeKey(),
                    event.scopeId(),
                    invitedBy,
                    resent,
                    event.occurredAt(),
                    1
            );
            List<Event> events = List.of(requested);
            outbox.produce("AccessInvitation", invitationId, events);
            return;
        }
        Id acceptedByRef = event.acceptedBy();
        if (currentStatus != InvitationStatus.ACCEPTED || acceptedByRef == null) {
            return;
        }
        String acceptedBy = acceptedByRef.getValue();
        AccessInvitationAcceptedIntegrationEvent integration = new AccessInvitationAcceptedIntegrationEvent(
                invitationId,
                event.inviteeEmail(),
                event.roleCode(),
                event.scopeKey(),
                event.scopeId(),
                invitedBy,
                acceptedBy,
                event.occurredAt(),
                1
        );
        List<Event> events = List.of(integration);
        outbox.produce("AccessInvitation", invitationId, events);
    }
}
