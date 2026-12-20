package com.merchant.application.port.outbound;

public interface IdentityAccessManagementPort {
    void replaceAccess(ReplaceAccessRequest request);
    void revokeAccess(RevokeAccessRequest request);
    void revokeSessionsByScope(String scopeKey, String scopeId);

    record ReplaceAccessRequest(
            String userId,
            String previousRoleCode,
            String roleCode,
            String scopeKey,
            String scopeId
    ) {
    }

    record RevokeAccessRequest(
            String userId,
            String roleCode,
            String scopeKey,
            String scopeId
    ) {
        public RevokeAccessRequest(
                String userId,
                String scopeKey,
                String scopeId
        ) {
            this(userId, null, scopeKey, scopeId);
        }
    }
}
