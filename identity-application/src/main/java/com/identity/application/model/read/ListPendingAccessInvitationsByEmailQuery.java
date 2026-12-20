package com.identity.application.model.read;

import com.grab.framework.cqrs.query.Query;
import com.identity.application.model.write.AccessInvitationResult;

import java.util.List;

public record ListPendingAccessInvitationsByEmailQuery(
        String inviteeEmail,
        String scopeKey
) implements Query<List<AccessInvitationResult>> {
}
