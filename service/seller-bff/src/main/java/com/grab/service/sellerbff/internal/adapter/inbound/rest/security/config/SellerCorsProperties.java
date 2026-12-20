package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties("security.api")
public record SellerCorsProperties(
        List<String> cors,
        List<String> corsAllowedMethods,
        List<String> corsAllowedHeaders
) {
}
