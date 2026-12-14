package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.C2CApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.FirstPartyRetailerApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantApplicationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantMemberController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerFirstPartyRetailerApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerFirstPartyRetailerApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {
                SellerMerchantMemberController.class,
                SellerMerchantApplicationController.class
        },
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class
        }
)
@ContextConfiguration(classes = {
        SellerMerchantMemberController.class,
        SellerMerchantApplicationController.class,
        SellerMerchantSecurityConfigurer.class,
        SellerMerchantSecurityConfigurerTest.TestSecurityConfig.class
})
class SellerMerchantSecurityConfigurerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerMerchantCommandService commandService;

    @MockitoBean
    private SellerMerchantQueryService queryService;

    @MockitoBean
    private SellerC2CApplicationCommandService c2CApplicationCommandService;

    @MockitoBean
    private SellerC2CApplicationQueryService c2CApplicationQueryService;

    @MockitoBean
    private SellerFirstPartyRetailerApplicationCommandService firstPartyCommandService;

    @MockitoBean
    private SellerFirstPartyRetailerApplicationQueryService firstPartyQueryService;

    @MockitoBean
    private MerchantMemberModelAssembler memberModelAssembler;

    @MockitoBean
    private MerchantModelAssembler merchantModelAssembler;

    @MockitoBean
    private C2CApplicationAssembler c2CApplicationAssembler;

    @MockitoBean
    private FirstPartyRetailerApplicationAssembler firstPartyRetailerApplicationAssembler;

    @Test
    void onboardingEndpointsAllowAuthenticatedUserWithoutAuthoritiesWhileInviteRequiresAuthority() throws Exception {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        MerchantMemberResponse memberResponse = new MerchantMemberResponse(
                "mem-1", "mer-1", "plat-1", "STAFF", "ACTIVE", "owner-1", null, now, now, now, 1L
        );
        when(commandService.acceptInvitation("mer-1", "mem-1", "plat-1")).thenReturn(memberResponse);
        when(memberModelAssembler.toModel(memberResponse)).thenReturn(EntityModel.of(memberResponse));

        MerchantResponse applicationResponse = new MerchantResponse(
                "app-1", "C2C", "DRAFT", "Legal Co", "Display Co", now, now
        );
        when(queryService.getMyApplication("app-1")).thenReturn(Optional.of(applicationResponse));
        when(merchantModelAssembler.toModel(applicationResponse)).thenReturn(EntityModel.of(applicationResponse));

        Authentication onboardingAuth = onboardingAuthentication("plat-1");
        RequestPostProcessor withOnboardingAuth = withAuthentication(onboardingAuth);

        mockMvc.perform(get("/api/v1/merchants/applications/app-1")
                        .with(withOnboardingAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchantId").value("app-1"));

        mockMvc.perform(post("/api/v1/merchants/mer-1/members/mem-1/accept")
                        .with(withOnboardingAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value("mem-1"));

        String invitePayload = """
                {
                  "targetUserId": "plat-2",
                  "role": "STAFF"
                }
                """;
        mockMvc.perform(post("/api/v1/merchants/mer-1/members/invite")
                        .with(withOnboardingAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invitePayload))
                .andExpect(status().isForbidden());
    }

    private static RequestPostProcessor withAuthentication(Authentication auth) {
        return request -> {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            request.getSession(true).setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    context
            );
            return request;
        };
    }

    private static Authentication onboardingAuthentication(String platformUserId) {
        AuthenticatedActor actor = new AuthenticatedActor(
                platformUserId,
                "http://localhost:9000",
                "sub-" + platformUserId,
                "invitee@grab.test",
                Set.of(),
                Set.of(),
                null,
                1L
        );
        SellerSecurityPrincipal principal = new SellerSecurityPrincipal(actor);
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "seller");
    }

    @Configuration(proxyBeanMethods = false)
    static class TestSecurityConfig {
        @Bean
        SecurityFilterChain testFilterChain(
                HttpSecurity http,
                SellerMerchantSecurityConfigurer configurer
        ) throws Exception {
            http.csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(access -> {
                        configurer.configure(access);
                        access.anyRequest().denyAll();
                    });
            return http.build();
        }
    }
}
