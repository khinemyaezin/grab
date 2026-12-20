package com.grab.service.contract.http.account.identity;

import java.util.Set;

public record ChangeAssignmentStatusHttpRequest(
        String assignmentId,
        String requestedStatus,
        String actorScopeKey,
        String actorScopeId,
        String actorUserId,
        Set<String> actorRoleCodes
) {}
