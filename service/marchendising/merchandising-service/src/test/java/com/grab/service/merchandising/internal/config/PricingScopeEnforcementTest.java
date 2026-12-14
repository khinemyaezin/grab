package com.grab.service.merchandising.internal.config;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.security.core.claim.GrabOidcClaims;
import com.grab.service.contract.http.merchandising.pricing.ListVariantPriceSetLinksHttpRequest;
import com.grab.service.contract.http.merchandising.pricing.PriceSetHttpResponse;
import com.grab.service.contract.http.merchandising.pricing.VariantPriceSetLinkHttpResponse;
import com.grab.service.merchandising.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.PriceListHttpAdapter;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.PriceSetHttpAdapter;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper.ListVariantPriceSetLinksHttpMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper.PriceListHttpMapper;
import com.grab.service.merchandising.pricing.internal.adapter.inbound.http.mapper.PriceSetHttpMapper;
import com.grab.service.merchandising.pricing.internal.security.PriceSetScopeTargetResolver;
import com.pricing.application.model.read.GetPriceSetQuery;
import com.pricing.application.model.read.ListVariantPriceSetLinksQuery;
import com.pricing.application.model.read.VariantPriceSetLinkResult;
import com.pricing.application.model.read.VariantPriceSetLinkView;
import com.pricing.application.port.outbound.VariantPriceSetLinkQueryPort;
import com.pricing.application.model.write.PriceSetResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {PriceSetHttpAdapter.class, PriceListHttpAdapter.class})
@ContextConfiguration(classes = {
        PriceSetHttpAdapter.class,
        PriceListHttpAdapter.class,
        InternalHttpExceptionHandler.class,
        MerchandisingAuthorizationConfig.class,
        PriceSetScopeTargetResolver.class,
        PricingScopeEnforcementTest.TestConfig.class
})
@ImportAutoConfiguration({AopAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class PricingScopeEnforcementTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "merchandisingCommandBus")
    private CommandBus commandBus;

    @MockitoBean(name = "merchandisingQueryBus")
    private QueryBus queryBus;

    @MockitoBean
    private PriceSetHttpMapper priceSetMapper;

    @MockitoBean
    private PriceListHttpMapper priceListMapper;

    @MockitoBean
    private ListVariantPriceSetLinksHttpMapper linksMapper;

    @MockitoBean
    private VariantPriceSetLinkQueryPort variantPriceSetLinkQueryPort;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesPriceSetOwnershipAndFiltersVariantLinksByMerchantScope() throws Exception {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        VariantPriceSetLinkView mer1Link = new VariantPriceSetLinkView(
                "var-1", "ps-1", "prod-1", "SKU-1", "mer-1", now, now
        );
        when(variantPriceSetLinkQueryPort.findByPriceSetId("ps-1")).thenReturn(List.of(mer1Link));

        GetPriceSetQuery priceSetQuery = mock(GetPriceSetQuery.class);
        PriceSetResult priceSetResult = mock(PriceSetResult.class);
        PriceSetHttpResponse priceSetResponse = new PriceSetHttpResponse("ps-1", List.of());
        when(priceSetMapper.toGetPriceSetQuery("ps-1")).thenReturn(priceSetQuery);
        when(queryBus.dispatch(priceSetQuery)).thenReturn(priceSetResult);
        when(priceSetMapper.toResponse(priceSetResult)).thenReturn(priceSetResponse);

        stubToken("tok-mer2", "merchant.account", "mer-2");
        mockMvc.perform(get("/internal/v1/pricing/price-sets/ps-1")
                        .header("Authorization", "Bearer tok-mer2"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        stubToken("tok-mer1", "merchant.account", "mer-1");
        mockMvc.perform(get("/internal/v1/pricing/price-sets/ps-1")
                        .header("Authorization", "Bearer tok-mer1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("ps-1"));

        ListVariantPriceSetLinksHttpRequest linksRequest = new ListVariantPriceSetLinksHttpRequest(List.of("var-1", "var-2"));
        ListVariantPriceSetLinksQuery linksQuery = mock(ListVariantPriceSetLinksQuery.class);
        List<VariantPriceSetLinkResult> rawResults = List.of(
                new VariantPriceSetLinkResult("var-1", "ps-1", "prod-1", "SKU-1", "mer-1"),
                new VariantPriceSetLinkResult("var-2", "ps-2", "prod-2", "SKU-2", "mer-2")
        );
        List<VariantPriceSetLinkHttpResponse> rawResponses = List.of(
                new VariantPriceSetLinkHttpResponse("var-1", "ps-1", "prod-1", "SKU-1", "mer-1"),
                new VariantPriceSetLinkHttpResponse("var-2", "ps-2", "prod-2", "SKU-2", "mer-2")
        );
        when(linksMapper.toQuery(linksRequest)).thenReturn(linksQuery);
        when(queryBus.dispatch(linksQuery)).thenReturn(rawResults);
        when(linksMapper.toResponse(rawResults)).thenReturn(rawResponses);

        mockMvc.perform(post("/internal/v1/pricing/variant-price-links")
                        .header("Authorization", "Bearer tok-mer1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"variantIds\":[\"var-1\",\"var-2\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].merchantId").value("mer-1"));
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
