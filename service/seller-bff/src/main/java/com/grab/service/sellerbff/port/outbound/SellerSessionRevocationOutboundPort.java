package com.grab.service.sellerbff.port.outbound;

public interface SellerSessionRevocationOutboundPort {

    void recordScopeSession(String scopeKey, String scopeId, String platformUserId, String sessionId);

    void evictScopeUserSessions(String scopeKey, String scopeId, String platformUserId);
}
