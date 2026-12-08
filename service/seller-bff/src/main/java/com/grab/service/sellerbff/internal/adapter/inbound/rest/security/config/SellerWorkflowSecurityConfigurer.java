package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import com.catalog.application.security.CatalogAuthorityManifest;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.HEAD;
import static org.springframework.http.HttpMethod.POST;

@Component
final class SellerWorkflowSecurityConfigurer implements SellerModuleSecurityConfigurer {

    @Override
    public void configure(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry access
    ) {
        access.requestMatchers(POST, "/api/v1/workflows/create-sellable-product")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(GET, "/api/v1/workflows/create-sellable-product/{workflowId}")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(HEAD, "/api/v1/workflows/create-sellable-product/{workflowId}")
                .hasAuthority(CatalogAuthorityManifest.READ);

        access.requestMatchers(POST, "/api/v1/workflows/update-sellable-product")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(GET, "/api/v1/workflows/update-sellable-product/{workflowId}")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(HEAD, "/api/v1/workflows/update-sellable-product/{workflowId}")
                .hasAuthority(CatalogAuthorityManifest.READ);

        access.requestMatchers(POST, "/api/v1/workflows/update-product-variant")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(GET, "/api/v1/workflows/update-product-variant/{workflowId}")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(HEAD, "/api/v1/workflows/update-product-variant/{workflowId}")
                .hasAuthority(CatalogAuthorityManifest.READ);
    }
}
