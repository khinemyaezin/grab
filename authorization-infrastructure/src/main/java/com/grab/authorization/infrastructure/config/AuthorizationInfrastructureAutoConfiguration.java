package com.grab.authorization.infrastructure.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.authorization.infrastructure.security.ActorAuthenticationToken;
import com.grab.authorization.infrastructure.security.InternalResourceServerSecurityConfig;
import com.grab.authorization.infrastructure.transport.ActorSnapshotCodec;
import com.grab.authorization.infrastructure.transport.SecurityContextMessagingRunner;
import com.grab.framework.messaging.consumer.BrokerActorContextRunner;
import com.grab.framework.outbox.OutboxActorHeaderSupplier;
import com.grab.framework.security.AuthenticatedActor;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

@AutoConfiguration(before = {
        OAuth2ResourceServerAutoConfiguration.class,
        SecurityAutoConfiguration.class
})
@Import(InternalResourceServerSecurityConfig.class)
public class AuthorizationInfrastructureAutoConfiguration {

    @Bean
    @ConditionalOnMissingBean(ActorSnapshotCodec.class)
    public ActorSnapshotCodec actorSnapshotCodec(ObjectProvider<ObjectMapper> objectMapperProvider) {
        ObjectMapper objectMapper = objectMapperProvider.getIfAvailable();
        if (objectMapper == null) {
            return new ActorSnapshotCodec();
        }
        return new ActorSnapshotCodec(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean(BrokerActorContextRunner.class)
    public BrokerActorContextRunner brokerActorContextRunner(ActorSnapshotCodec actorSnapshotCodec) {
        return new SecurityContextMessagingRunner(actorSnapshotCodec);
    }

    @Bean
    @ConditionalOnMissingBean(OutboxActorHeaderSupplier.class)
    public OutboxActorHeaderSupplier outboxActorHeaderSupplier(ActorSnapshotCodec actorSnapshotCodec) {
        return () -> {
            SecurityContext context = SecurityContextHolder.getContext();
            if (context == null) {
                return null;
            }
            Authentication authentication = context.getAuthentication();
            if (authentication instanceof ActorAuthenticationToken actorToken) {
                AuthenticatedActor actor = actorToken.actor();
                return actorSnapshotCodec.encode(actor);
            }
            if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedActor actor) {
                return actorSnapshotCodec.encode(actor);
            }
            return null;
        };
    }
}
