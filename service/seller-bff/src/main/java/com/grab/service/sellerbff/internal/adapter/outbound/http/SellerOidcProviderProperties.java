package com.grab.service.sellerbff.internal.adapter.outbound.http;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

import java.net.URI;
import java.time.Duration;

@ConfigurationProperties("grab.seller-oidc")
public record SellerOidcProviderProperties(
        String issuer,
        String clientId,
        String clientSecret,
        URI postLogout,
        String logoutEndpoint,
        String revocationEndpoint,
        String scopeUserRevocationEndpoint,
        @DefaultValue("2s") Duration connectTimeout,
        @DefaultValue("6s") Duration readTimeout
) {
    public SellerOidcProviderProperties {
        connectTimeout = connectTimeout == null ? Duration.ofSeconds(2) : connectTimeout;
        readTimeout = readTimeout == null ? Duration.ofSeconds(6) : readTimeout;
        logoutEndpoint = blankToNull(logoutEndpoint);
        revocationEndpoint = blankToNull(revocationEndpoint);
        scopeUserRevocationEndpoint = blankToNull(scopeUserRevocationEndpoint);
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    @Override
    public String toString() {
        return "SellerOidcProviderProperties[redacted]";
    }
}
