package com.grab.service.channel.internal.config;

import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.channel.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.SalesChannelManagementHttpAdapter;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.FindWebsiteChannelHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.GetSalesChannelHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.ListSalesChannelsHttpMapper;
import com.grab.service.channel.saleschannel.internal.adapter.inbound.http.mapper.ProvisionSalesChannelHttpMapper;
import com.grab.service.channel.saleschannel.internal.security.SalesChannelScopeTargetResolver;
import com.grab.security.core.claim.GrabOidcClaims;
import com.grab.service.contract.http.channel.saleschannel.SalesChannelHttpResponse;
import com.saleschannel.application.model.read.GetSalesChannelQuery;
import com.saleschannel.application.model.read.SalesChannelResult;
import com.saleschannel.application.model.read.SalesChannelView;
import com.saleschannel.application.port.outbound.SalesChannelQueryPort;
import com.saleschannel.domain.enums.ChannelOwner;
import com.saleschannel.domain.enums.ChannelStatus;
import com.saleschannel.domain.enums.ChannelType;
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
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SalesChannelManagementHttpAdapter.class)
@ContextConfiguration(classes = {
        SalesChannelManagementHttpAdapter.class,
        InternalHttpExceptionHandler.class,
        ChannelAuthorizationConfig.class,
        SalesChannelScopeTargetResolver.class,
        ChannelScopeEnforcementTest.TestConfig.class
})
@ImportAutoConfiguration({AopAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class ChannelScopeEnforcementTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "channelCommandBus")
    private CommandBus commandBus;

    @MockitoBean(name = "channelQueryBus")
    private QueryBus queryBus;

    @MockitoBean
    private ProvisionSalesChannelHttpMapper provisionMapper;

    @MockitoBean
    private GetSalesChannelHttpMapper getChannelMapper;

    @MockitoBean
    private ListSalesChannelsHttpMapper listChannelsMapper;

    @MockitoBean
    private FindWebsiteChannelHttpMapper findWebsiteChannelMapper;

    @MockitoBean
    private SalesChannelQueryPort salesChannelQueryPort;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUpChannel() {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        SalesChannelView channel = new SalesChannelView(
                "ch-1",
                "Main Store",
                ChannelType.WEBSITE,
                ChannelOwner.SELLER,
                "mer-9",
                ChannelStatus.ENABLED,
                now,
                now,
                1L
        );
        when(salesChannelQueryPort.findById("ch-1")).thenReturn(Optional.of(channel));
        when(salesChannelQueryPort.findById("ch-missing")).thenReturn(Optional.empty());
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesSalesChannelOwnershipAndScopeIdMatch() throws Exception {
        GetSalesChannelQuery getQuery = mock(GetSalesChannelQuery.class);
        SalesChannelResult result = mock(SalesChannelResult.class);
        SalesChannelHttpResponse response = new SalesChannelHttpResponse(
                "ch-1", "Main Store", "WEBSITE", "SELLER", "mer-9", "ENABLED", "Singapore", "SGD"
        );
        when(getChannelMapper.toQuery("ch-1", null)).thenReturn(getQuery);
        when(queryBus.dispatch(getQuery)).thenReturn(result);
        when(getChannelMapper.toResponse(result)).thenReturn(response);

        stubToken("tok-mer9", "merchant.account", "mer-9");
        mockMvc.perform(get("/internal/v1/sales-channels/ch-1")
                        .header("Authorization", "Bearer tok-mer9"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.salesChannelId").value("ch-1"));

        stubToken("tok-mer-other", "merchant.account", "mer-OTHER");
        mockMvc.perform(get("/internal/v1/sales-channels/ch-1")
                        .header("Authorization", "Bearer tok-mer-other"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        mockMvc.perform(post("/internal/v1/sales-channels/provision-website")
                        .header("Authorization", "Bearer tok-mer-other")
                        .param("merchantId", "mer-9")
                        .param("countryCode", "SG"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        verify(commandBus, never()).dispatch(any());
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
