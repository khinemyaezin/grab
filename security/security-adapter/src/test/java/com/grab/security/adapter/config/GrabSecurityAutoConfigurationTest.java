package com.grab.security.adapter.config;

import com.grab.security.core.scope.ScopeAuthorizationEngine;
import com.grab.security.adapter.aop.ScopeValidationAspect;
import com.grab.security.adapter.security.ActorAuthenticationToken;
import com.grab.security.adapter.security.JwtToActorAuthenticationConverter;
import com.grab.security.adapter.transport.ActorSnapshotCodec;
import com.grab.framework.messaging.consumer.BrokerActorContextRunner;
import com.grab.framework.outbox.OutboxActorHeaderSupplier;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.JwkSetUriJwtDecoderBuilderCustomizer;
import org.springframework.boot.autoconfigure.security.oauth2.resource.servlet.OAuth2ResourceServerAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.web.servlet.WebMvcAutoConfiguration;
import org.springframework.boot.test.context.runner.WebApplicationContextRunner;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.mock.http.client.MockClientHttpRequest;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;

class GrabSecurityAutoConfigurationTest {

    private final WebApplicationContextRunner contextRunner = new WebApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(
                    WebMvcAutoConfiguration.class,
                    GrabSecurityAutoConfiguration.class,
                    OAuth2ResourceServerAutoConfiguration.class,
                    SecurityAutoConfiguration.class
            ));

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registersResourceServerFilterChainWhenJwtDecoderIsPresent() {
        contextRunner
                .withBean(JwtDecoder.class, () -> mock(JwtDecoder.class))
                .run(context -> {
                    assertThat(context).hasSingleBean(SecurityFilterChain.class);
                    assertThat(context).hasSingleBean(JwtToActorAuthenticationConverter.class);
                    assertThat(context).hasSingleBean(ActorSnapshotCodec.class);
                    assertThat(context).hasSingleBean(BrokerActorContextRunner.class);
                    assertThat(context).hasSingleBean(OutboxActorHeaderSupplier.class);
                    assertThat(context).hasSingleBean(ScopeAuthorizationEngine.class);
                    assertThat(context).hasSingleBean(ScopeValidationAspect.class);
                });
    }

    @Test
    void backsOffResourceServerFilterChainWhenNeitherPropertyNorDecoderConfigured() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(GrabSecurityAutoConfiguration.class))
                .run(context -> {
                    assertThat(context).doesNotHaveBean(SecurityFilterChain.class);
                    assertThat(context).hasSingleBean(OutboxActorHeaderSupplier.class);
                    assertThat(context).hasSingleBean(BrokerActorContextRunner.class);
                });
    }

    @Test
    void outboxActorHeaderSupplierEncodesCurrentActorFromSecurityContextHolder() {
        new WebApplicationContextRunner()
                .withConfiguration(AutoConfigurations.of(GrabSecurityAutoConfiguration.class))
                .run(context -> {
                    OutboxActorHeaderSupplier supplier = context.getBean(OutboxActorHeaderSupplier.class);
                    ActorSnapshotCodec codec = context.getBean(ActorSnapshotCodec.class);
                    assertThat(supplier.currentEncodedActor()).isNull();

                    AuthenticatedActor actor = new AuthenticatedActor(
                            "plat-1",
                            "http://localhost:9000",
                            "sub-1",
                            "seller@grab.test",
                            Set.of("MERCHANT_OWNER"),
                            Set.of("INVENTORY_WRITE"),
                            new AccessContext("assign-1", "merchant.account", "mer-9"),
                            2L
                    );
                    SecurityContext securityContext = SecurityContextHolder.createEmptyContext();
                    securityContext.setAuthentication(new ActorAuthenticationToken(actor, "jwt-ignored"));
                    SecurityContextHolder.setContext(securityContext);

                    String encoded = supplier.currentEncodedActor();
                    assertThat(encoded).isNotBlank();
                    assertThat(codec.decode(encoded)).isEqualTo(actor);
                });
    }

    @Test
    void autoConfiguredJwtDecoderAllowsAtJwtEvenWhenAnotherCustomizerIsRegistered() throws Exception {
        RSAKey rsaKey = new RSAKeyGenerator(2048).keyID("key-1").generate();
        String jwksJson = new JWKSet(rsaKey.toPublicJWK()).toString();
        byte[] jwksBytes = jwksJson.getBytes(StandardCharsets.UTF_8);
        RestTemplate stubRest = new RestTemplate((uri, method) -> {
            MockClientHttpResponse response = new MockClientHttpResponse(jwksBytes, HttpStatus.OK);
            HttpHeaders headers = response.getHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            return new MockClientHttpRequest(method, uri) {
                @Override
                protected ClientHttpResponse executeInternal() {
                    return response;
                }
            };
        });
        JwkSetUriJwtDecoderBuilderCustomizer customRestCustomizer = builder -> builder.restOperations(stubRest);

        contextRunner
                .withPropertyValues("spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://auth.local/oauth2/jwks")
                .withBean("customRestCustomizer", JwkSetUriJwtDecoderBuilderCustomizer.class, () -> customRestCustomizer)
                .run(context -> {
                    assertThat(context).hasSingleBean(JwtDecoder.class);
                    assertThat(context.getBeansOfType(JwkSetUriJwtDecoderBuilderCustomizer.class)).hasSize(2);
                    JwtDecoder decoder = context.getBean(JwtDecoder.class);

                    Instant now = Instant.now();
                    JWTClaimsSet claims = new JWTClaimsSet.Builder()
                            .subject("sub-1")
                            .issuer("http://localhost:9000")
                            .issueTime(Date.from(now))
                            .expirationTime(Date.from(now.plusSeconds(300)))
                            .build();

                    JWSHeader atJwtHeader = new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .keyID("key-1")
                            .type(new JOSEObjectType("at+jwt"))
                            .build();
                    SignedJWT atJwt = new SignedJWT(atJwtHeader, claims);
                    atJwt.sign(new RSASSASigner(rsaKey));
                    Jwt decodedAtJwt = decoder.decode(atJwt.serialize());
                    assertThat(decodedAtJwt.getSubject()).isEqualTo("sub-1");

                    JWSHeader standardJwtHeader = new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .keyID("key-1")
                            .type(JOSEObjectType.JWT)
                            .build();
                    SignedJWT standardJwt = new SignedJWT(standardJwtHeader, claims);
                    standardJwt.sign(new RSASSASigner(rsaKey));
                    Jwt decodedStandardJwt = decoder.decode(standardJwt.serialize());
                    assertThat(decodedStandardJwt.getSubject()).isEqualTo("sub-1");

                    JWSHeader badTypeHeader = new JWSHeader.Builder(JWSAlgorithm.RS256)
                            .keyID("key-1")
                            .type(new JOSEObjectType("secevent+jwt"))
                            .build();
                    SignedJWT badJwt = new SignedJWT(badTypeHeader, claims);
                    badJwt.sign(new RSASSASigner(rsaKey));
                    assertThatThrownBy(() -> decoder.decode(badJwt.serialize()))
                            .isInstanceOf(JwtException.class);
                });
    }
}
