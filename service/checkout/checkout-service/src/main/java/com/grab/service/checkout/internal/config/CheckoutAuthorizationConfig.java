package com.grab.service.checkout.internal.config;

import com.grab.security.adapter.security.InternalHttpPublicRoutes;
import com.grab.security.core.ScopeDeclaration;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration(proxyBeanMethods = false)
public class CheckoutAuthorizationConfig {

    @Bean
    public ScopeHierarchyGraph checkoutScopeHierarchyGraph() {
        List<ScopeDeclaration> declarations = List.of(
                new ScopeDeclaration("merchant.account", null),
                new ScopeDeclaration("merchant.storefront", "merchant.account"),
                new ScopeDeclaration("inventory.fulfillment-location", "merchant.account")
        );
        return ScopeHierarchyGraph.fromDeclarations(declarations);
    }

    @Bean
    public InternalHttpPublicRoutes checkoutPublicRoutes() {
        return InternalHttpPublicRoutes.of("/internal/v1/carts/**");
    }
}
