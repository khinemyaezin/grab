package com.grab.service.account.internal.config;

import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.identity.internal.adapter.inbound.http.AccountAuthenticationHttpAdapter;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ResolveActiveSubjectHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.VerifyAccountCredentialsHttpMapper;
import com.grab.service.account.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.account.merchant.internal.adapter.inbound.http.MerchantStorefrontHttpAdapter;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeStorefrontLifecycleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.CreateStorefrontHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetStorefrontHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListStorefrontsByMerchantHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateStorefrontProfileHttpMapper;
import com.grab.service.account.merchant.internal.security.StorefrontScopeTargetResolver;
import com.grab.service.contract.http.account.identity.AccountSubjectHttpResponse;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.grab.security.core.claim.GrabOidcClaims;
import com.identity.application.model.read.ActiveSubjectView;
import com.identity.application.model.read.ResolveActiveSubjectQuery;
import com.merchant.application.model.read.GetStorefrontQuery;
import com.merchant.application.model.read.StorefrontView;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.port.outbound.StorefrontQueryPort;
import com.merchant.domain.enums.StorefrontStatus;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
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

import java.time.Instant;
import java.util.Optional;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {MerchantStorefrontHttpAdapter.class, AccountAuthenticationHttpAdapter.class})
@ContextConfiguration(classes = {
        MerchantStorefrontHttpAdapter.class,
        AccountAuthenticationHttpAdapter.class,
        InternalHttpExceptionHandler.class,
        AccountAuthorizationConfig.class,
        StorefrontScopeTargetResolver.class,
        AccountScopeEnforcementTest.TestConfig.class
})
@ImportAutoConfiguration({AopAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class AccountScopeEnforcementTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "accountCommandBus")
    private CommandBus commandBus;

    @MockitoBean(name = "accountQueryBus")
    private QueryBus queryBus;

    @MockitoBean
    private CreateStorefrontHttpMapper createStorefrontMapper;

    @MockitoBean
    private UpdateStorefrontProfileHttpMapper updateProfileMapper;

    @MockitoBean
    private ChangeStorefrontLifecycleHttpMapper lifecycleMapper;

    @MockitoBean
    private GetStorefrontHttpMapper getStorefrontMapper;

    @MockitoBean
    private ListStorefrontsByMerchantHttpMapper listStorefrontsMapper;

    @MockitoBean
    private VerifyAccountCredentialsHttpMapper verifyMapper;

    @MockitoBean
    private ResolveActiveSubjectHttpMapper resolveMapper;

    @MockitoBean
    private StorefrontQueryPort storefrontQueryPort;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUpStorefront() {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        StorefrontView view = new StorefrontView(
                "sf-1",
                "mer-9",
                "ch-1",
                "Main Storefront",
                "main-sf",
                StorefrontStatus.ACTIVE,
                null,
                now,
                now,
                1L
        );
        when(storefrontQueryPort.findById("sf-1")).thenReturn(Optional.of(view));
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesStorefrontOwnershipForMerchantAndStorefrontAndKeepsPreAuthPublic() throws Exception {
        GetStorefrontQuery query = mock(GetStorefrontQuery.class);
        StorefrontResult result = mock(StorefrontResult.class);
        StorefrontHttpResponse response = new StorefrontHttpResponse(
                "sf-1", "mer-9", "ch-1", "Main Storefront", "main-sf", "ACTIVE", null, null, null, 1L
        );
        when(getStorefrontMapper.toQuery("sf-1", "mer-9")).thenReturn(query);
        when(queryBus.dispatch(query)).thenReturn(result);
        when(getStorefrontMapper.toResponse(result)).thenReturn(response);

        stubToken("tok-mer9", "merchant.account", "mer-9");
        mockMvc.perform(get("/internal/v1/merchants/mer-9/storefronts/sf-1")
                        .header("Authorization", "Bearer tok-mer9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storefrontId").value("sf-1"));

        stubToken("tok-sf1", "merchant.storefront", "sf-1");
        mockMvc.perform(get("/internal/v1/merchants/mer-9/storefronts/sf-1")
                        .header("Authorization", "Bearer tok-sf1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.storefrontId").value("sf-1"));

        stubToken("tok-sf2", "merchant.storefront", "sf-2");
        mockMvc.perform(get("/internal/v1/merchants/mer-9/storefronts/sf-1")
                        .header("Authorization", "Bearer tok-sf2"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        ResolveActiveSubjectQuery subjectQuery = mock(ResolveActiveSubjectQuery.class);
        ActiveSubjectView subjectView = mock(ActiveSubjectView.class);
        AccountSubjectHttpResponse subjectResponse = new AccountSubjectHttpResponse("plat-1", 1L);
        when(resolveMapper.toQuery("plat-1")).thenReturn(subjectQuery);
        when(queryBus.dispatch(subjectQuery)).thenReturn(subjectView);
        when(resolveMapper.toResponse(subjectView)).thenReturn(subjectResponse);
        mockMvc.perform(get("/internal/v1/identity/account-auth/subjects/plat-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("plat-1"));
    }

    private void stubToken(String tokenValue, String scopeKey, String scopeId) {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Jwt jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .subject("sub-1")
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .claim(GrabOidcClaims.PLATFORM_USER_ID, "plat-1")
                .claim(GrabOidcClaims.EMAIL, "owner@grab.test")
                .claim(GrabOidcClaims.ASSIGNMENT_ID, "assign-1")
                .claim(GrabOidcClaims.SCOPE_KEY, scopeKey)
                .claim(GrabOidcClaims.SCOPE_ID, scopeId)
                .build();
        when(jwtDecoder.decode(tokenValue)).thenReturn(jwt);
    }

    @Configuration(proxyBeanMethods = false)
    static class TestConfig {
        @Bean
        JwtDecoder testJwtDecoderPlaceholder() {
            return mock(JwtDecoder.class);
        }
    }
}
