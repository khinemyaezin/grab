package com.grab.service.account.internal.config;

import com.grab.security.adapter.security.InternalHttpPublicRoutes;
import com.grab.security.core.ScopeDeclaration;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

@Configuration(proxyBeanMethods = false)
public class AccountAuthorizationConfig {

    public static final String IDENTITY_PLATFORM_SCOPE_KEY = "identity.platform";
    public static final String INTERNAL_SCIM_SCOPE_KEY = "internal.scim";

    @Bean
    public ScopeHierarchyGraph accountScopeHierarchyGraph() {
        List<ScopeDeclaration> declarations = new ArrayList<>();
        ScopeDeclaration platformScope = new ScopeDeclaration(IDENTITY_PLATFORM_SCOPE_KEY, null);
        ScopeDeclaration internalScimScope = new ScopeDeclaration(INTERNAL_SCIM_SCOPE_KEY, null);
        declarations.add(platformScope);
        declarations.add(internalScimScope);
        declarations.addAll(MerchantScopeManifest.SCOPES);
        return ScopeHierarchyGraph.fromDeclarations(declarations);
    }

    @Bean
    public InternalHttpPublicRoutes accountPublicRoutes() {
        return InternalHttpPublicRoutes.of(
                "/internal/v1/identity/account-auth/**",
                "/internal/v1/identity/registrations/**",
                "/internal/v1/storefronts/by-slug/**"
        );
    }
}
