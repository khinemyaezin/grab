package com.grab.service.authorizationserver.application.port.outbound;

public interface ScopeSessionRevokerPort {
    void revokeByUserAndScope(String iamUserId, String scopeKey, String scopeId);
}
