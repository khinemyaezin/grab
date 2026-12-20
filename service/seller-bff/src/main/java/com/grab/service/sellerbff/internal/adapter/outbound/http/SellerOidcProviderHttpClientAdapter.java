package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.sellerbff.port.outbound.SellerOidcProviderOutboundPort;
import io.netty.channel.ChannelOption;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriComponentsBuilder;
import reactor.netty.http.client.HttpClient;

import java.net.URI;
import java.util.Objects;

@Component
@EnableConfigurationProperties(SellerOidcProviderProperties.class)
public class SellerOidcProviderHttpClientAdapter implements SellerOidcProviderOutboundPort {

    private static final Logger log = Loggers.getLogger(SellerOidcProviderHttpClientAdapter.class);

    private final SellerOidcProviderProperties properties;
    private final WebClient revocationWebClient;

    public SellerOidcProviderHttpClientAdapter(
            SellerOidcProviderProperties properties,
            WebClient.Builder webClientBuilder
    ) {
        this.properties = Objects.requireNonNull(properties, "properties is required");
        Objects.requireNonNull(webClientBuilder, "webClientBuilder is required");
        int connectTimeoutMillis = (int) properties.connectTimeout().toMillis();
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeoutMillis)
                .responseTimeout(properties.readTimeout());
        ReactorClientHttpConnector connector = new ReactorClientHttpConnector(httpClient);
        this.revocationWebClient = webClientBuilder.clone()
                .clientConnector(connector)
                .build();
    }

    @Override
    public URI registerUri() {
        return URI.create(properties.issuer() + "/register");
    }

    @Override
    public URI logoutDestination(String idTokenHint, String discoveredLogoutEndpoint) {
        String logoutEndpoint = firstNonBlank(properties.logoutEndpoint(), discoveredLogoutEndpoint);
        if (logoutEndpoint != null && idTokenHint != null && !idTokenHint.isBlank()) {
            UriComponentsBuilder builder = UriComponentsBuilder.fromUriString(logoutEndpoint)
                    .queryParam("id_token_hint", idTokenHint);
            if (properties.postLogout() != null) {
                builder.queryParam("post_logout_redirect_uri", properties.postLogout());
            }
            return builder.build().toUri();
        }
        return properties.postLogout() != null ? properties.postLogout() : URI.create("/");
    }

    @Override
    public void revokeTokens(String discoveredRevocationEndpoint, String refreshToken, String accessToken) {
        String revocationUri = firstNonBlank(properties.revocationEndpoint(), discoveredRevocationEndpoint);
        if (revocationUri == null) {
            return;
        }
        revokeToken(revocationUri, refreshToken, "refresh_token");
        revokeToken(revocationUri, accessToken, "access_token");
    }

    @Override
    public void revokeScopeUserAuthorizations(String platformUserId, String scopeKey, String scopeId) {
        if (platformUserId == null || platformUserId.isBlank()
                || scopeKey == null || scopeKey.isBlank()
                || scopeId == null || scopeId.isBlank()) {
            return;
        }
        String fallbackEndpoint = properties.issuer() == null || properties.issuer().isBlank()
                ? null
                : properties.issuer() + "/internal/v1/oauth2/revocations/scope-user";
        String endpoint = firstNonBlank(properties.scopeUserRevocationEndpoint(), fallbackEndpoint);
        if (endpoint == null) {
            return;
        }
        RevokeScopeUserPayload payload = new RevokeScopeUserPayload(platformUserId, scopeKey, scopeId);
        try {
            revocationWebClient.post()
                    .uri(endpoint)
                    .headers(headers -> headers.setBasicAuth(properties.clientId(), properties.clientSecret()))
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(payload)
                    .retrieve()
                    .toBodilessEntity()
                    .block(properties.readTimeout());
        } catch (RuntimeException exception) {
            log.warn("Failed to revoke OAuth2 grants for userId={} scopeId={}: {}",
                    platformUserId, scopeId, exception.getMessage());
        }
    }

    private record RevokeScopeUserPayload(String platformUserId, String scopeKey, String scopeId) {}

    private void revokeToken(String revocationUri, String tokenValue, String tokenTypeHint) {
        if (tokenValue == null || tokenValue.isBlank()) {
            return;
        }
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("token", tokenValue);
        form.add("token_type_hint", tokenTypeHint);
        try {
            revocationWebClient.post()
                    .uri(revocationUri)
                    .headers(headers -> headers.setBasicAuth(properties.clientId(), properties.clientSecret()))
                    .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(BodyInserters.fromFormData(form))
                    .retrieve()
                    .toBodilessEntity()
                    .block(properties.readTimeout());
        } catch (RuntimeException exception) {
            log.warn("Failed to revoke OAuth2 {} during logout: {}", tokenTypeHint, exception.getMessage());
        }
    }

    private static String firstNonBlank(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        if (fallback != null && !fallback.isBlank()) {
            return fallback.trim();
        }
        return null;
    }
}
