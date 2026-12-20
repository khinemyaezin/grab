package com.grab.service.account.identity.internal.adapter.outbound.event;

import com.grab.framework.event.DomainEventProducer;
import com.grab.service.contract.event.account.identity.AccessInvitationAcceptedIntegrationEvent;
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
        if (event == null || event.currentStatus() != InvitationStatus.ACCEPTED || event.acceptedBy() == null) {
            return;
        }
        String invitationId = event.invitationId() == null ? null : event.invitationId().getValue();
        String invitedBy = event.invitedBy() == null ? null : event.invitedBy().getValue();
        String acceptedBy = event.acceptedBy().getValue();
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
        outbox.produce("AccessInvitation", invitationId, List.of(integration));
    }
}
