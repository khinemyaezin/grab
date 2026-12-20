package com.grab.service.account.internal.config;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.security.core.claim.GrabOidcClaims;
import com.grab.service.account.identity.internal.adapter.inbound.http.IdentitySelfProfileHttpAdapter;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GetUserProfileHttpMapper;
import com.grab.service.account.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.identity.application.model.read.GetUserProfileQuery;
import com.identity.application.model.read.GetUserProfileResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = IdentitySelfProfileHttpAdapter.class)
@ContextConfiguration(classes = {
        IdentitySelfProfileHttpAdapter.class,
        InternalHttpExceptionHandler.class,
        AccountAuthorizationConfig.class,
        IdentityProfileScopeEnforcementTest.TestConfig.class
})
@ImportAutoConfiguration({AopAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class IdentityProfileScopeEnforcementTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "accountQueryBus")
    private QueryBus queryBus;

    @MockitoBean
    private GetUserProfileHttpMapper getUserProfileMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void currentUserProfileRejectsUnauthenticatedRequests() throws Exception {
        MockHttpServletRequestBuilder request = get("/internal/v1/identity/users/me");
        mockMvc.perform(request)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void currentUserProfileAllowsOnboardingAndAnyValidScopeForAuthenticatedActor() throws Exception {
        stubProfileLookup("plat-1", "seller@grab.test");

        stubOnboardingToken("tok-onboarding", "plat-1");
        mockMvc.perform(get("/internal/v1/identity/users/me")
                        .header("Authorization", "Bearer tok-onboarding"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("plat-1"))
                .andExpect(jsonPath("$.email").value("seller@grab.test"));

        stubScopedToken("tok-inv", "plat-1", "inventory.fulfillment-location", "loc-1");
        mockMvc.perform(get("/internal/v1/identity/users/me")
                        .header("Authorization", "Bearer tok-inv"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("plat-1"));

        stubScopedToken("tok-cust", "plat-1", "customer.account", "cust-1");
        mockMvc.perform(get("/internal/v1/identity/users/me")
                        .header("Authorization", "Bearer tok-cust"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("plat-1"));

        stubScopedToken("tok-mer", "plat-1", "merchant.account", "mer-1");
        mockMvc.perform(get("/internal/v1/identity/users/me")
                        .header("Authorization", "Bearer tok-mer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("plat-1"));

        stubScopedToken("tok-global", "plat-1", "global", "global");
        mockMvc.perform(get("/internal/v1/identity/users/me")
                        .header("Authorization", "Bearer tok-global"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("plat-1"));
    }

    @Test
    void currentUserProfileReturnsNotFoundWhenProfileMissingOrNotFoundExceptionThrown() throws Exception {
        GetUserProfileQuery missingQuery = mock(GetUserProfileQuery.class);
        when(getUserProfileMapper.toQuery("plat-null")).thenReturn(missingQuery);
        when(queryBus.dispatch(missingQuery)).thenReturn(null);

        stubOnboardingToken("tok-null", "plat-null");
        mockMvc.perform(get("/internal/v1/identity/users/me")
                        .header("Authorization", "Bearer tok-null"))
                .andExpect(status().isNotFound());

        GetUserProfileQuery notFoundQuery = mock(GetUserProfileQuery.class);
        when(getUserProfileMapper.toQuery("plat-missing")).thenReturn(notFoundQuery);
        MessageSource notFoundSource = new NotFoundMessageSource();
        DomainException notFoundException = new TestNotFoundDomainException(notFoundSource);
        when(queryBus.dispatch(notFoundQuery)).thenThrow(notFoundException);

        stubOnboardingToken("tok-missing", "plat-missing");
        mockMvc.perform(get("/internal/v1/identity/users/me")
                        .header("Authorization", "Bearer tok-missing"))
                .andExpect(status().isNotFound());
    }

    private void stubProfileLookup(String userId, String email) {
        GetUserProfileQuery query = mock(GetUserProfileQuery.class);
        GetUserProfileResult result = mock(GetUserProfileResult.class);
        UserDetailHttpResponse response = new UserDetailHttpResponse(
                userId,
                email,
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of()
        );
        when(getUserProfileMapper.toQuery(userId)).thenReturn(query);
        when(queryBus.dispatch(query)).thenReturn(result);
        when(getUserProfileMapper.toResponse(result)).thenReturn(response);
    }

    private void stubOnboardingToken(String tokenValue, String platformUserId) {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Instant expiresAt = now.plusSeconds(600);
        Jwt jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .subject("sub-" + platformUserId)
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(GrabOidcClaims.PLATFORM_USER_ID, platformUserId)
                .claim(GrabOidcClaims.EMAIL, "seller@grab.test")
                .claim(GrabOidcClaims.ONBOARDING_SCOPE, "true")
                .build();
        when(jwtDecoder.decode(tokenValue)).thenReturn(jwt);
    }

    private void stubScopedToken(String tokenValue, String platformUserId, String scopeKey, String scopeId) {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Instant expiresAt = now.plusSeconds(600);
        Jwt jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .subject("sub-" + platformUserId)
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(GrabOidcClaims.PLATFORM_USER_ID, platformUserId)
                .claim(GrabOidcClaims.EMAIL, "seller@grab.test")
                .claim(GrabOidcClaims.ASSIGNMENT_ID, "assign-1")
                .claim(GrabOidcClaims.SCOPE_KEY, scopeKey)
                .claim(GrabOidcClaims.SCOPE_ID, scopeId)
                .build();
        when(jwtDecoder.decode(tokenValue)).thenReturn(jwt);
    }

    private static final class NotFoundMessageSource implements MessageSource {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.NOT_FOUND;
        }

        @Override
        public String code() {
            return "idn.service.user.not_found";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    private static final class TestNotFoundDomainException extends DomainException {
        private TestNotFoundDomainException(MessageSource messageSource) {
            super(messageSource, "User not found");
        }
    }

    @Configuration(proxyBeanMethods = false)
    static class TestConfig {
        @Bean
        JwtDecoder testJwtDecoderPlaceholder() {
            return mock(JwtDecoder.class);
        }
    }
}
