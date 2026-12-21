package com.grab.service.channel.internal.config;

import com.grab.security.adapter.security.InternalHttpPublicRoutes;
import com.grab.security.core.ScopeDeclaration;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class ChannelAuthorizationConfig {

    @Bean
    public ScopeHierarchyGraph channelScopeHierarchyGraph() {
        List<ScopeDeclaration> declarations = MerchantScopeManifest.SCOPES;
        return ScopeHierarchyGraph.fromDeclarations(declarations);
    }

    @Bean
    public InternalHttpPublicRoutes channelPublicRoutes() {
        return InternalHttpPublicRoutes.of(
                "/internal/v1/storefront-discovery/**",
                "/internal/v1/sales-channels/*/context/**",
                "/internal/v1/sales-channels/website",
                "/internal/v1/regions/**"
        );
    }
}
