package com.grab.service.authorizationserver.adapter.outbound.http;

import com.grab.security.core.claim.GrabOidcClaims;
import com.grab.service.authorizationserver.config.AuthorizationClientPolicies;
import com.grab.service.authorizationserver.config.AuthorizationIssuerProperties;
import com.grab.service.authorizationserver.core.token.AuthorizationSigningKeys;
import io.netty.channel.ChannelOption;
import org.slf4j.MDC;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Set;

@Configuration(proxyBeanMethods = false)
public class AccountHttpClientConfig {

    private static final String TRACE_ID_KEY = "traceId";
    private static final String TRACE_HEADER = "X-Trace-Id";
    private static final String INTERNAL_SCIM_SCOPE_KEY = "internal.scim";
    private static final String INTERNAL_SCIM_SCOPE_ID = "*";
    private static final String SERVICE_SUBJECT = "authorization-server";

    @Bean(name = "authorizationAccountWebClient")
    public WebClient authorizationAccountWebClient(
            WebClient.Builder builder,
            AuthorizationIssuerProperties properties,
            ObjectProvider<AuthorizationSigningKeys> signingKeysProvider,
            ObjectProvider<AuthorizationClientPolicies> clientPoliciesProvider) {
        String configuredBaseUrl = properties.accountBaseUrl();
        String baseUrl = configuredBaseUrl != null && !configuredBaseUrl.isBlank()
                ? configuredBaseUrl
                : "http://localhost:8081";
        int connectTimeout = Math.max(100, properties.accountConnectTimeout());
        Duration readTimeout = Duration.ofMillis(Math.max(100, properties.accountReadTimeout()));
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, connectTimeout)
                .responseTimeout(readTimeout);

        AuthorizationSigningKeys signingKeys = signingKeysProvider.getIfAvailable();
        AuthorizationClientPolicies clientPolicies = clientPoliciesProvider.getIfAvailable();

        WebClient.Builder configured = builder.clone()
                .baseUrl(baseUrl)
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .filter(traceIdPropagationFilter());

        if (signingKeys != null && properties.issuer() != null && !properties.issuer().isBlank()) {
            configured = configured.filter(serviceTokenFilter(properties, signingKeys, clientPolicies));
        }

        return configured.build();
    }

    private ExchangeFilterFunction serviceTokenFilter(
            AuthorizationIssuerProperties properties,
            AuthorizationSigningKeys signingKeys,
            AuthorizationClientPolicies clientPolicies) {
        NimbusJwtEncoder encoder = new NimbusJwtEncoder(signingKeys.source());
        Set<String> configuredAudiences = clientPolicies != null ? clientPolicies.audiences() : Set.of();
        List<String> audiences = configuredAudiences.isEmpty()
                ? List.of("grab-seller-api")
                : List.copyOf(configuredAudiences);

        return (request, next) -> {
            String bearerToken = mintServiceJwt(encoder, signingKeys.currentId(), properties.issuer(), audiences);
            ClientRequest authenticated = ClientRequest.from(request)
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + bearerToken)
                    .build();
            return next.exchange(authenticated);
        };
    }

    private static String mintServiceJwt(
            NimbusJwtEncoder encoder,
            String keyId,
            String issuer,
            List<String> audiences) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(60);
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256)
                .keyId(keyId)
                .type("at+jwt")
                .build();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(issuer)
                .subject(SERVICE_SUBJECT)
                .audience(audiences)
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(GrabOidcClaims.SCOPE_KEY, INTERNAL_SCIM_SCOPE_KEY)
                .claim(GrabOidcClaims.SCOPE_ID, INTERNAL_SCIM_SCOPE_ID)
                .build();
        JwtEncoderParameters parameters = JwtEncoderParameters.from(header, claims);
        Jwt encoded = encoder.encode(parameters);
        return encoded.getTokenValue();
    }

    private ExchangeFilterFunction traceIdPropagationFilter() {
        return (request, next) -> {
            String traceId = MDC.get(TRACE_ID_KEY);
            if (traceId == null || traceId.isBlank()) {
                return next.exchange(request);
            }
            ClientRequest traced = ClientRequest.from(request)
                    .header(TRACE_HEADER, traceId)
                    .build();
            return next.exchange(traced);
        };
    }
}
