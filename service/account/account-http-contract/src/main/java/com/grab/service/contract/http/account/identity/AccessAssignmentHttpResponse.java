package com.grab.service.contract.http.account.identity;

public record AccessAssignmentHttpResponse(
        String id,
        String userId,
        String roleCode,
        String scopeKey,
        String scopeId,
        String status,
        String assignedBy,
        String createdAt,
        String updatedAt,
        String expiresAt
) {}
