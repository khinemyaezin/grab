package com.grab.service.merchandising.internal.config;

import com.grab.security.adapter.security.InternalHttpPublicRoutes;
import com.grab.security.core.ScopeDeclaration;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.inventory.application.security.InventoryScopeManifest;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class MerchandisingAuthorizationConfig {

    @Bean
    public ScopeHierarchyGraph merchandisingScopeHierarchyGraph() {
        List<ScopeDeclaration> combined = new ArrayList<>();
        combined.addAll(MerchantScopeManifest.SCOPES);
        combined.addAll(InventoryScopeManifest.SCOPES);
        return ScopeHierarchyGraph.fromDeclarations(combined);
    }

    @Bean
    public InternalHttpPublicRoutes merchandisingPublicRoutes() {
        return InternalHttpPublicRoutes.of(
                "/internal/v1/catalog/discovery/**",
                "/internal/v1/inventory/availability/facts",
                "/internal/v1/pricing/quotes/**"
        );
    }
}
