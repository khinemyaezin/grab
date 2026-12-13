package com.grab.security.adapter.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.security.core.scope.ScopeAuthorizationEngine;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.grab.security.core.scope.ScopeTargetResolver;
import com.grab.security.adapter.aop.ScopeValidationAspect;
import com.grab.security.adapter.aop.SpelScopeRequirementResolver;
import com.grab.security.adapter.security.InternalResourceServerSecurityConfig;
import com.grab.security.adapter.transport.ActorSnapshotCodec;
import com.grab.security.adapter.transport.SecurityContextMessagingRunner;
import com.grab.security.adapter.transport.SecurityContextOutboxActorHeaderSupplier;
import com.grab.framework.messaging.consumer.BrokerActorContextRunner;
import com.grab.framework.outbox.OutboxActorHeaderSupplier;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

import java.util.List;

@AutoConfiguration(beforeName = {
        "org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration",
        "org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration"
})
@Import(InternalResourceServerSecurityConfig.class)
public class GrabSecurityAutoConfiguration {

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
        return new SecurityContextOutboxActorHeaderSupplier(actorSnapshotCodec);
    }

    @Bean
    @ConditionalOnMissingBean(ScopeAuthorizationEngine.class)
    public ScopeAuthorizationEngine scopeAuthorizationEngine(
            ObjectProvider<ScopeHierarchyGraph> hierarchyGraphProvider,
            ObjectProvider<ScopeTargetResolver> resolversProvider
    ) {
        ScopeHierarchyGraph hierarchyGraph = hierarchyGraphProvider.getIfAvailable(ScopeHierarchyGraph::empty);
        List<ScopeTargetResolver> resolvers = resolversProvider.orderedStream().toList();
        return new ScopeAuthorizationEngine(hierarchyGraph, resolvers);
    }

    @Bean
    @ConditionalOnClass(Aspect.class)
    @ConditionalOnMissingBean(SpelScopeRequirementResolver.class)
    public SpelScopeRequirementResolver spelScopeRequirementResolver() {
        return new SpelScopeRequirementResolver();
    }

    @Bean
    @ConditionalOnClass(Aspect.class)
    @ConditionalOnMissingBean(ScopeValidationAspect.class)
    public ScopeValidationAspect scopeValidationAspect(
            ScopeAuthorizationEngine authorizationEngine,
            SpelScopeRequirementResolver requirementResolver
    ) {
        return new ScopeValidationAspect(authorizationEngine, requirementResolver);
    }
}
