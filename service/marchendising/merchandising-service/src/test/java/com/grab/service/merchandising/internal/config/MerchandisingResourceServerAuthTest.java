package com.grab.service.merchandising.internal.config;

import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.security.adapter.security.ActorAuthenticationToken;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.claim.GrabOidcClaims;
import com.grab.service.contract.http.merchandising.inventory.CreateFacilityLocationHttpRequest;
import com.grab.service.contract.http.merchandising.inventory.FacilityLocationHttpResponse;
import com.grab.service.merchandising.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.InventoryFacilityHttpAdapter;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.InventoryFacilityHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.SearchLocationsHttpMapper;
import com.inventory.application.model.write.CreateLocationCommand;
import com.inventory.application.model.write.LocationResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.BadJwtException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InventoryFacilityHttpAdapter.class)
@ContextConfiguration(classes = {
        InventoryFacilityHttpAdapter.class,
        InternalHttpExceptionHandler.class,
        MerchandisingAuthorizationConfig.class,
        MerchandisingResourceServerAuthTest.TestConfig.class
})
@ImportAutoConfiguration({AopAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class MerchandisingResourceServerAuthTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "merchandisingCommandBus")
    private CommandBus commandBus;

    @MockitoBean(name = "merchandisingQueryBus")
    private QueryBus queryBus;

    @MockitoBean
    private InventoryFacilityHttpMapper facilityMapper;

    @MockitoBean
    private SearchLocationsHttpMapper searchLocationsMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @Test
    void rejectsMissingBearerTokenWith401ProblemDetail() throws Exception {
        mockMvc.perform(post("/internal/v1/inventory/facilities/locations")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"merchantId\":\"mer-9\",\"code\":\"WH-1\",\"name\":\"Main\",\"type\":\"WAREHOUSE\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("sec.auth.unauthenticated"))
                .andExpect(jsonPath("$.category").value("UNAUTHORIZED"));
    }

    @Test
    void rejectsInvalidBearerTokenWith401ProblemDetail() throws Exception {
        when(jwtDecoder.decode("bad-token")).thenThrow(new BadJwtException("Invalid signature"));

        mockMvc.perform(post("/internal/v1/inventory/facilities/locations")
                        .header("Authorization", "Bearer bad-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"merchantId\":\"mer-9\",\"code\":\"WH-1\",\"name\":\"Main\",\"type\":\"WAREHOUSE\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("sec.auth.unauthenticated"));
    }

    @Test
    void populatesActorAuthenticationTokenInSecurityContextHolderForValidJwt() throws Exception {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Jwt jwt = Jwt.withTokenValue("valid-jwt")
                .header("alg", "RS256")
                .subject("sub-1")
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(now.plusSeconds(600))
                .claim(GrabOidcClaims.PLATFORM_USER_ID, "plat-1")
                .claim(GrabOidcClaims.EMAIL, "owner@merchant.test")
                .claim(GrabOidcClaims.ASSIGNMENT_ID, "assign-1")
                .claim(GrabOidcClaims.SCOPE_KEY, "merchant.account")
                .claim(GrabOidcClaims.SCOPE_ID, "mer-9")
                .claim(GrabOidcClaims.ROLE, "MERCHANT_OWNER")
                .claim(GrabOidcClaims.AUTHORITIES, List.of("INVENTORY_WRITE"))
                .claim("authentication_version", 2L)
                .build();
        when(jwtDecoder.decode("valid-jwt")).thenReturn(jwt);

        CreateLocationCommand command = mock(CreateLocationCommand.class);
        LocationResult result = mock(LocationResult.class);
        FacilityLocationHttpResponse response = new FacilityLocationHttpResponse(
                "loc-1",
                "mer-9",
                "WH-1",
                "Main",
                "WAREHOUSE",
                true
        );
        when(facilityMapper.toCreateLocationCommand(any(CreateFacilityLocationHttpRequest.class)))
                .thenReturn(command);
        when(facilityMapper.toLocationResponse(result)).thenReturn(response);

        AtomicReference<Authentication> capturedAuth = new AtomicReference<>();
        when(commandBus.dispatch(command)).thenAnswer(invocation -> {
            capturedAuth.set(SecurityContextHolder.getContext().getAuthentication());
            return result;
        });

        mockMvc.perform(post("/internal/v1/inventory/facilities/locations")
                        .header("Authorization", "Bearer valid-jwt")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"merchantId\":\"mer-9\",\"code\":\"WH-1\",\"name\":\"Main\",\"type\":\"WAREHOUSE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("loc-1"));

        assertThat(capturedAuth.get()).isInstanceOf(ActorAuthenticationToken.class);
        ActorAuthenticationToken actorToken = (ActorAuthenticationToken) capturedAuth.get();
        AuthenticatedActor actor = actorToken.actor();
        assertThat(actor.platformUserId()).isEqualTo("plat-1");
        assertThat(actor.accessContext()).isEqualTo(new AccessContext("assign-1", "merchant.account", "mer-9"));
        assertThat(actor.roles()).isEqualTo(Set.of("MERCHANT_OWNER"));
        assertThat(actor.authorities()).isEqualTo(Set.of("INVENTORY_WRITE"));
        assertThat(actor.authenticationVersion()).isEqualTo(2L);
        assertThat(actorToken.bearerToken()).contains("valid-jwt");
    }

    @Configuration(proxyBeanMethods = false)
    static class TestConfig {
        @Bean
        JwtDecoder testJwtDecoderPlaceholder() {
            return mock(JwtDecoder.class);
        }
    }
}
