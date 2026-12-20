package com.grab.service.contract.http.account.identity;

import java.util.List;

public record UserDetailHttpResponse(
        String id,
        String email,
        String status,
        String createdAt,
        List<AccessContextInfo> accessContexts
) {
    public record AccessContextInfo(
            String assignmentId,
            String roleCode,
            String scopeKey,
            String scopeId,
            String status
    ) {}
}
