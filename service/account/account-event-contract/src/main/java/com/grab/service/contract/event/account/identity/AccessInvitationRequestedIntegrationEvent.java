package com.grab.service.contract.event.account.identity;

import com.grab.framework.domain.Event;

import java.time.Instant;

public record AccessInvitationRequestedIntegrationEvent(
        String invitationId,
        String inviteeEmail,
        String roleCode,
        String scopeKey,
        String scopeId,
        String invitedBy,
        boolean resent,
        Instant occurredAt,
        int version
) implements Event {
}
