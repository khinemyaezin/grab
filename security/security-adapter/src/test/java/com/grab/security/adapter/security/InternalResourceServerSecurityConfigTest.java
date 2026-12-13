package com.grab.security.adapter.security;

import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = InternalResourceServerSecurityConfigTest.StubController.class,
        properties = "spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:9000/oauth2/jwks"
)
@ContextConfiguration(classes = {
        InternalResourceServerSecurityConfigTest.StubController.class,
        InternalResourceServerSecurityConfigTest.TestConfig.class
})
@ImportAutoConfiguration({SecurityAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class InternalResourceServerSecurityConfigTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void permitsConfiguredPublicRoutesAndHealthWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/internal/v1/public/ping"))
                .andExpect(status().isOk());
    }

    @Test
    void returnsProblemDetail401WhenAuthenticationIsMissing() throws Exception {
        mockMvc.perform(get("/internal/v1/protected/ping"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.code").value("sec.auth.unauthenticated"))
                .andExpect(jsonPath("$.category").value("UNAUTHORIZED"));
    }

    @Test
    void returnsProblemDetail403WhenAuthenticatedActorIsDenied() throws Exception {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Jwt jwt = Jwt.withTokenValue("valid.jwt")
                .header("alg", "RS256")
                .subject("sub-1")
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(300))
                .claim("platform_user_id", "plat-1")
                .claim("email", "seller@grab.test")
                .claim("scope_key", "merchant.account")
                .claim("scope_id", "mer-1")
                .claim("authorities", List.of("READ"))
                .build();
        when(jwtDecoder.decode("valid.jwt")).thenReturn(jwt);

        mockMvc.perform(get("/internal/v1/protected/forbidden")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer valid.jwt"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.access.denied"))
                .andExpect(jsonPath("$.category").value("FORBIDDEN"));
    }

    @Test
    void resolvesActorFromSecurityContextHolderHelper() {
        SecurityContextHolder.clearContext();
        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of(),
                Set.of(),
                new AccessContext("a1", "merchant.account", "mer-1"),
                1L
        );
        Authentication token = new ActorAuthenticationToken(actor, "jwt");
        SecurityContextHolder.getContext().setAuthentication(token);

        try {
            org.assertj.core.api.Assertions.assertThat(SecurityContextActorResolver.currentAuthenticatedActor())
                    .contains(actor);
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @RestController
    static class StubController {

        @GetMapping("/actuator/health")
        String health() {
            return "UP";
        }

        @GetMapping("/internal/v1/public/ping")
        String publicPing() {
            return "pong";
        }

        @GetMapping("/internal/v1/protected/ping")
        String protectedPing() {
            return "secret";
        }

        @GetMapping("/internal/v1/protected/forbidden")
        String forbidden() {
            throw new AccessDeniedException("Not allowed");
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class TestConfig {

        @Bean
        InternalHttpPublicRoutes publicRoutes() {
            return InternalHttpPublicRoutes.of("/internal/v1/public/**");
        }
    }
}
