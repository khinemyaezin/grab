package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import com.identity.application.security.IdentityAuthorityManifest;
import com.merchant.application.security.MerchantAuthorityManifest;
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
final class SellerMerchantSecurityConfigurer implements SellerModuleSecurityConfigurer {
    @Override
    public void configure(AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry access) {
        access.requestMatchers(GET, "/api/v1/onboarding",
                        "/api/v1/onboarding/applications",
                        "/api/v1/onboarding/applications/b2c",
                        "/api/v1/onboarding/applications/c2c",
                        "/api/v1/merchants",
                        "/api/v1/merchants/{merchantId}")
                .authenticated();
        access.requestMatchers(HEAD, "/api/v1/onboarding",
                        "/api/v1/onboarding/applications",
                        "/api/v1/onboarding/applications/b2c",
                        "/api/v1/onboarding/applications/c2c",
                        "/api/v1/merchants",
                        "/api/v1/merchants/{merchantId}")
                .authenticated();
        access.requestMatchers(POST, "/api/v1/onboarding/applications",
                        "/api/v1/onboarding/applications/b2c",
                        "/api/v1/onboarding/applications/c2c")
                .authenticated();
        access.requestMatchers(PATCH, "/api/v1/merchants/{merchantId}")
                .authenticated();
        access.requestMatchers(GET, "/api/v1/merchants/{merchantId}/roles",
                        "/api/v1/merchants/{merchantId}/roles/authorities")
                .hasAuthority(IdentityAuthorityManifest.ROLE_READ);
        access.requestMatchers(HEAD, "/api/v1/merchants/{merchantId}/roles",
                        "/api/v1/merchants/{merchantId}/roles/authorities")
                .hasAuthority(IdentityAuthorityManifest.ROLE_READ);
        access.requestMatchers(POST, "/api/v1/merchants/{merchantId}/roles/**")
                .hasAuthority(IdentityAuthorityManifest.ROLE_WRITE);
        access.requestMatchers(PUT, "/api/v1/merchants/{merchantId}/roles/**")
                .hasAuthority(IdentityAuthorityManifest.ROLE_WRITE);
        access.requestMatchers(DELETE, "/api/v1/merchants/{merchantId}/roles/**")
                .hasAuthority(IdentityAuthorityManifest.ROLE_WRITE);
        access.requestMatchers(GET, "/api/v1/merchants/{merchantId}/members",
                        "/api/v1/merchants/{merchantId}/members/{memberId}")
                .hasAuthority(IdentityAuthorityManifest.ACCESS_ASSIGNMENT_READ);
        access.requestMatchers(HEAD, "/api/v1/merchants/{merchantId}/members",
                        "/api/v1/merchants/{merchantId}/members/{memberId}")
                .hasAuthority(IdentityAuthorityManifest.ACCESS_ASSIGNMENT_READ);
        access.requestMatchers(POST, "/api/v1/merchants/{merchantId}/access-invitations")
                .hasAuthority(IdentityAuthorityManifest.ACCESS_INVITATION_WRITE);
        access.requestMatchers(PATCH, "/api/v1/merchants/{merchantId}/members/{memberId}/role")
                .hasAuthority(IdentityAuthorityManifest.ACCESS_ASSIGNMENT_WRITE);
        access.requestMatchers(DELETE, "/api/v1/merchants/{merchantId}/members/{memberId}")
                .hasAuthority(IdentityAuthorityManifest.ACCESS_ASSIGNMENT_WRITE);
        access.requestMatchers(GET, "/api/v1/merchants/{merchantId}/storefronts")
                .hasAuthority(MerchantAuthorityManifest.STOREFRONT_READ);
        access.requestMatchers(HEAD, "/api/v1/merchants/{merchantId}/storefronts")
                .hasAuthority(MerchantAuthorityManifest.STOREFRONT_READ);
        access.requestMatchers(POST, "/api/v1/merchants/{merchantId}/storefronts")
                .hasAuthority(MerchantAuthorityManifest.STOREFRONT_WRITE);
        access.requestMatchers(GET, "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}")
                .hasAuthority(MerchantAuthorityManifest.STOREFRONT_READ);
        access.requestMatchers(HEAD, "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}")
                .hasAuthority(MerchantAuthorityManifest.STOREFRONT_READ);
        access.requestMatchers(PATCH, "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}")
                .hasAuthority(MerchantAuthorityManifest.STOREFRONT_WRITE);
        access.requestMatchers(POST, "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}/media/uploads",
                        "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}/activate",
                        "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}/suspend",
                        "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}/reactivate",
                        "/api/v1/merchants/{merchantId}/storefronts/{storefrontId}/close")
                .hasAuthority(MerchantAuthorityManifest.STOREFRONT_WRITE);
    }
}
