package com.grab.service.merchandising.internal.config;

import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.security.core.scope.ScopeAuthorizationException;
import com.grab.security.adapter.security.ActorAuthenticationToken;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.impl.CommonId;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.claim.GrabOidcClaims;
import com.grab.service.merchandising.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.event.LocationDeactivationEventListener;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.InventoryFacilityHttpAdapter;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.InventoryFacilityHttpMapper;
import com.grab.service.merchandising.inventory.internal.adapter.inbound.http.mapper.SearchLocationsHttpMapper;
import com.grab.service.merchandising.inventory.internal.security.BinScopeTargetResolver;
import com.grab.service.merchandising.inventory.internal.security.LocationScopeTargetResolver;
import com.grab.service.merchandising.inventory.internal.security.ZoneScopeTargetResolver;
import com.inventory.application.model.read.GetZoneQuery;
import com.inventory.application.model.read.LocationView;
import com.inventory.application.model.read.ZoneView;
import com.inventory.application.model.write.DeactivateZoneCommand;
import com.inventory.application.port.outbound.BinQueryPort;
import com.inventory.application.port.outbound.LocationQueryPort;
import com.inventory.application.port.outbound.ZoneQueryPort;
import com.inventory.domain.aggregate.Zone;
import com.inventory.domain.enums.LocationType;
import com.inventory.domain.enums.ZoneType;
import com.inventory.domain.event.LocationDeactivatedEvent;
import com.inventory.domain.port.outbound.ZoneRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.aop.AopAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = InventoryFacilityHttpAdapter.class)
@ContextConfiguration(classes = {
        InventoryFacilityHttpAdapter.class,
        LocationDeactivationEventListener.class,
        InternalHttpExceptionHandler.class,
        MerchandisingAuthorizationConfig.class,
        LocationScopeTargetResolver.class,
        ZoneScopeTargetResolver.class,
        BinScopeTargetResolver.class,
        MerchandisingScopeEnforcementTest.TestConfig.class
})
@ImportAutoConfiguration({AopAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class MerchandisingScopeEnforcementTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @MockitoBean(name = "merchandisingCommandBus")
    private CommandBus commandBus;

    @MockitoBean(name = "merchandisingQueryBus")
    private QueryBus queryBus;

    @MockitoBean
    private InventoryFacilityHttpMapper facilityMapper;

    @MockitoBean
    private SearchLocationsHttpMapper searchLocationsMapper;

    @MockitoBean
    private LocationQueryPort locationQueryPort;

    @MockitoBean
    private ZoneQueryPort zoneQueryPort;

    @MockitoBean
    private BinQueryPort binQueryPort;

    @MockitoBean
    private ZoneRepository zoneRepository;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @BeforeEach
    void setUpQueries() {
        LocationView locationOne = new LocationView(
                "loc-1",
                "mer-9",
                "WH-1",
                "Main Warehouse",
                LocationType.WAREHOUSE,
                "1 Main St",
                null,
                "Singapore",
                "SG",
                "018989",
                "SG",
                true
        );
        ZoneView zoneOne = new ZoneView("zone-1", "Z-1", "Cold Zone", ZoneType.STORAGE, true, "loc-1");
        ZoneView orphanZone = new ZoneView("zone-orphan", "Z-O", "Orphan", ZoneType.STORAGE, true, "loc-missing");

        when(locationQueryPort.findById("loc-1")).thenReturn(Optional.of(locationOne));
        when(locationQueryPort.findById("loc-missing")).thenReturn(Optional.empty());
        when(zoneQueryPort.findById("zone-1")).thenReturn(Optional.of(zoneOne));
        when(zoneQueryPort.findById("zone-orphan")).thenReturn(Optional.of(orphanZone));
        when(zoneQueryPort.findById("zone-missing")).thenReturn(Optional.empty());
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesZoneOwnershipChainForMerchantLocationGlobalAndDeniesOthers() throws Exception {
        DeactivateZoneCommand deactivateCmd = mock(DeactivateZoneCommand.class);
        when(facilityMapper.toDeactivateZoneCommand("zone-1")).thenReturn(deactivateCmd);

        stubToken("token-mer9", "merchant.account", "mer-9");
        mockMvc.perform(post("/internal/v1/inventory/facilities/zones/zone-1/deactivate")
                        .header("Authorization", "Bearer token-mer9"))
                .andExpect(status().isNoContent());

        stubToken("token-loc1", "inventory.fulfillment-location", "loc-1");
        mockMvc.perform(post("/internal/v1/inventory/facilities/zones/zone-1/deactivate")
                        .header("Authorization", "Bearer token-loc1"))
                .andExpect(status().isNoContent());

        stubToken("token-global", "global", "*");
        mockMvc.perform(post("/internal/v1/inventory/facilities/zones/zone-1/deactivate")
                        .header("Authorization", "Bearer token-global"))
                .andExpect(status().isNoContent());

        stubToken("token-mer-other", "merchant.account", "mer-OTHER");
        mockMvc.perform(post("/internal/v1/inventory/facilities/zones/zone-1/deactivate")
                        .header("Authorization", "Bearer token-mer-other"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"))
                .andExpect(jsonPath("$.category").value("FORBIDDEN"));

        stubToken("token-loc2", "inventory.fulfillment-location", "loc-2");
        mockMvc.perform(post("/internal/v1/inventory/facilities/zones/zone-1/deactivate")
                        .header("Authorization", "Bearer token-loc2"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));
    }

    @Test
    void passesNotFoundThroughToDomainAndFailsClosedOnUnresolvableAndContextMissing() throws Exception {
        GetZoneQuery missingQuery = mock(GetZoneQuery.class);
        when(facilityMapper.toZoneQuery("zone-missing")).thenReturn(missingQuery);
        when(queryBus.dispatch(missingQuery)).thenReturn(null);

        stubToken("token-mer-other", "merchant.account", "mer-OTHER");
        mockMvc.perform(get("/internal/v1/inventory/facilities/zones/zone-missing")
                        .header("Authorization", "Bearer token-mer-other"))
                .andExpect(status().isNotFound());

        stubToken("token-mer9", "merchant.account", "mer-9");
        mockMvc.perform(post("/internal/v1/inventory/facilities/zones/zone-orphan/deactivate")
                        .header("Authorization", "Bearer token-mer9"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        Jwt noContextJwt = Jwt.withTokenValue("token-onboarding")
                .header("alg", "RS256")
                .subject("sub-1")
                .issuer("http://localhost:9000")
                .issuedAt(Instant.parse("2026-12-13T00:00:00Z"))
                .expiresAt(Instant.parse("2026-12-13T01:00:00Z"))
                .claim(GrabOidcClaims.PLATFORM_USER_ID, "plat-1")
                .claim(GrabOidcClaims.EMAIL, "owner@grab.test")
                .build();
        when(jwtDecoder.decode("token-onboarding")).thenReturn(noContextJwt);
        mockMvc.perform(post("/internal/v1/inventory/facilities/locations")
                        .header("Authorization", "Bearer token-onboarding")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"merchantId\":\"mer-9\",\"code\":\"WH-1\",\"name\":\"Main\",\"type\":\"WAREHOUSE\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.context_missing"));

        verify(commandBus, never()).dispatch(any());
    }

    @Test
    void enforcesRequireScopeOnEventListenerViaAopProxy() {
        LocationDeactivatedEvent event = new LocationDeactivatedEvent(
                new CommonId("loc-1"),
                "WH-1",
                LocalDateTime.of(2026, 12, 13, 0, 0)
        );
        Zone zone = Zone.create(
                new CommonId("zone-1"),
                new CommonId("loc-1"),
                "Z-1",
                "Cold Zone",
                ZoneType.STORAGE
        );
        when(zoneRepository.findAllActiveByLocationId(any())).thenReturn(List.of(zone));

        setSecurityContext("merchant.account", "mer-OTHER");
        assertThatThrownBy(() -> eventPublisher.publishEvent(event))
                .isInstanceOf(ScopeAuthorizationException.class);
        verify(commandBus, never()).dispatch(any());

        setSecurityContext("merchant.account", "mer-9");
        eventPublisher.publishEvent(event);
        verify(commandBus).dispatch(any(DeactivateZoneCommand.class));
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
                .claim(GrabOidcClaims.ROLE, "MERCHANT_OWNER")
                .claim(GrabOidcClaims.AUTHORITIES, List.of("INVENTORY_WRITE"))
                .build();
        when(jwtDecoder.decode(tokenValue)).thenReturn(jwt);
    }

    private static void setSecurityContext(String scopeKey, String scopeId) {
        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of("MERCHANT_OWNER"),
                Set.of("INVENTORY_WRITE"),
                new AccessContext("assign-1", scopeKey, scopeId),
                1L
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new ActorAuthenticationToken(actor, "jwt"));
        SecurityContextHolder.setContext(context);
    }

    @Configuration(proxyBeanMethods = false)
    static class TestConfig {
        @Bean
        JwtDecoder testJwtDecoderPlaceholder() {
            return mock(JwtDecoder.class);
        }
    }
}
