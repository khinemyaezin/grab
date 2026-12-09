package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AuthorizeHttpRequestsConfigurer;
import org.springframework.stereotype.Component;

import static org.springframework.http.HttpMethod.GET;

@Component
final class SellerEventStreamSecurityConfigurer implements SellerModuleSecurityConfigurer {

    @Override
    public void configure(
            AuthorizeHttpRequestsConfigurer<HttpSecurity>.AuthorizationManagerRequestMatcherRegistry access
    ) {
        access.requestMatchers(GET, "/api/v1/events/stream").authenticated();
    }
}
