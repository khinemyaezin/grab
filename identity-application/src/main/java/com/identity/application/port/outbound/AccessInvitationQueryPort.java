package com.identity.application.port.outbound;

import com.identity.application.model.read.AccessInvitationView;

import java.time.Instant;
import java.util.List;

public interface AccessInvitationQueryPort {
    List<AccessInvitationView> findPendingByInviteeEmail(String inviteeEmail, Instant now);

    List<AccessInvitationView> findPendingByScope(String scopeKey, String scopeId, Instant now);
}
