package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import com.catalog.application.security.CatalogAuthorityManifest;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.HEAD;
import static org.springframework.http.HttpMethod.PATCH;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;

@Component
final class SellerCatalogSecurityConfigurer implements SellerModuleSecurityConfigurer {
    @Override
    public void configure(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry access) {
        access.requestMatchers(GET, "/api/v1/catalog")
                .authenticated();
        access.requestMatchers(HEAD, "/api/v1/catalog")
                .authenticated();
        access.requestMatchers(GET, "/api/v1/catalog/products",
                        "/api/v1/catalog/products/{productId}",
                        "/api/v1/catalog/products/{productId}/quick-listing",
                        "/api/v1/catalog/products/by-slug/{slug}",
                        "/api/v1/catalog/products/{productId}/variants/{variantId}",
                        "/api/v1/catalog/products/quick-listing-context")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(HEAD, "/api/v1/catalog/products",
                        "/api/v1/catalog/products/{productId}",
                        "/api/v1/catalog/products/{productId}/quick-listing",
                        "/api/v1/catalog/products/by-slug/{slug}",
                        "/api/v1/catalog/products/{productId}/variants/{variantId}",
                        "/api/v1/catalog/quick-listing-context")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(POST, "/api/v1/catalog/products",
                        "/api/v1/catalog/products/{productId}/publish",
                        "/api/v1/catalog/products/{productId}/suspend",
                        "/api/v1/catalog/products/{productId}/restore",
                        "/api/v1/catalog/products/{productId}/variants/{variantId}/restore",
                        "/api/v1/catalog/media/staged-uploads",
                        "/api/v1/catalog/media/products/{productId}/uploads",
                        "/api/v1/catalog/media/products/{productId}/variants/{variantId}/batch")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(POST, "/api/v1/catalog/variation-matrix")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(PUT, "/api/v1/catalog/products/{productId}",
                        "/api/v1/catalog/products/{productId}/descriptions",
                        "/api/v1/catalog/media/products/{productId}")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(DELETE, "/api/v1/catalog/products/{productId}",
                        "/api/v1/catalog/products/{productId}/variants/{variantId}")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(PATCH, "/api/v1/catalog/products/{productId}/status")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(GET, "/api/v1/catalog/categories/tree",
                        "/api/v1/catalog/categories/leaf-nodes",
                        "/api/v1/catalog/categories/{categoryId}",
                        "/api/v1/catalog/categories/{categoryId}/children",
                        "/api/v1/variant-options",
                        "/api/v1/variant-options/types")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(HEAD, "/api/v1/catalog/categories/tree",
                        "/api/v1/catalog/categories/leaf-nodes",
                        "/api/v1/catalog/categories/{categoryId}",
                        "/api/v1/catalog/categories/{categoryId}/children",
                        "/api/v1/variant-options",
                        "/api/v1/variant-options/types")
                .hasAuthority(CatalogAuthorityManifest.READ);
        access.requestMatchers(POST, "/api/v1/catalog/categories")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
        access.requestMatchers(DELETE, "/api/v1/catalog/categories/{categoryId}")
                .hasAuthority(CatalogAuthorityManifest.WRITE);
    }
}
