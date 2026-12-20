package com.grab.service.sellerbff.internal.adapter.outbound.redis;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.sellerbff.port.outbound.SellerSessionRevocationOutboundPort;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Set;

@Component
public class SellerRedisSessionRevocationAdapter implements SellerSessionRevocationOutboundPort {

    private static final Logger log = Loggers.getLogger(SellerRedisSessionRevocationAdapter.class);

    private final StringRedisTemplate redisTemplate;
    private final SessionRepository<? extends Session> sessionRepository;
    private final String redisNamespace;
    private final Duration sessionTimeout;

    public SellerRedisSessionRevocationAdapter(
            ObjectProvider<StringRedisTemplate> redisTemplateProvider,
            ObjectProvider<SessionRepository<? extends Session>> sessionRepositoryProvider,
            @Value("${grab.seller-oidc.redis-namespace:grab:seller}") String redisNamespace,
            @Value("${grab.seller-oidc.session-timeout:7d}") Duration sessionTimeout
    ) {
        this.redisTemplate = redisTemplateProvider.getIfAvailable();
        this.sessionRepository = sessionRepositoryProvider.getIfAvailable();
        this.redisNamespace = redisNamespace != null && !redisNamespace.isBlank() ? redisNamespace : "grab:seller";
        this.sessionTimeout = sessionTimeout != null ? sessionTimeout : Duration.ofDays(7);
    }

    @Override
    public void recordScopeSession(String scopeKey, String scopeId, String platformUserId, String sessionId) {
        if (redisTemplate == null || isBlank(scopeKey) || isBlank(scopeId)
                || isBlank(platformUserId) || isBlank(sessionId)) {
            return;
        }
        String indexKey = buildIndexKey(scopeKey, scopeId, platformUserId);
        try {
            redisTemplate.opsForSet().add(indexKey, sessionId);
            redisTemplate.expire(indexKey, sessionTimeout);
        } catch (RuntimeException exception) {
            log.warn("Failed to index seller session scopeKey={} scopeId={}: {}",
                    scopeKey, scopeId, exception.getMessage());
        }
    }

    @Override
    public void evictScopeUserSessions(String scopeKey, String scopeId, String platformUserId) {
        if (redisTemplate == null || sessionRepository == null
                || isBlank(scopeKey) || isBlank(scopeId) || isBlank(platformUserId)) {
            return;
        }
        String indexKey = buildIndexKey(scopeKey, scopeId, platformUserId);
        try {
            Set<String> sessionIds = redisTemplate.opsForSet().members(indexKey);
            if (sessionIds != null) {
                for (String sessionId : sessionIds) {
                    if (sessionId != null && !sessionId.isBlank()) {
                        sessionRepository.deleteById(sessionId);
                    }
                }
            }
            redisTemplate.delete(indexKey);
        } catch (RuntimeException exception) {
            log.warn("Failed to evict seller sessions for userId={} scopeId={}: {}",
                    platformUserId, scopeId, exception.getMessage());
        }
    }

    private String buildIndexKey(String scopeKey, String scopeId, String platformUserId) {
        return redisNamespace + ":scope-user-sessions:" + scopeKey + ":" + scopeId + ":" + platformUserId;
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
