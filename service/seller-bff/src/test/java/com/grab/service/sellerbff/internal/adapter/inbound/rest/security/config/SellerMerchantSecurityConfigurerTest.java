package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.config;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessInvitationModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.BusinessMerchantApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.C2CApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.SellerMerchantRoleModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantAccessInvitationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantApplicationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantMemberController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantRoleController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerSessionAccessInvitationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.AcceptMerchantInvitationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantRootController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerOnboardingRootController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerIdentityAdminCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerIdentityAdminQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {
                SellerMerchantRootController.class,
                SellerOnboardingRootController.class,
                SellerMerchantMemberController.class,
                SellerMerchantAccessInvitationController.class,
                SellerSessionAccessInvitationController.class,
                SellerMerchantRoleController.class,
                SellerMerchantApplicationController.class
        },
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class
        }
)
@ContextConfiguration(classes = {
        SellerMerchantRootController.class,
        SellerOnboardingRootController.class,
        SellerMerchantMemberController.class,
        SellerMerchantAccessInvitationController.class,
        SellerSessionAccessInvitationController.class,
        SellerMerchantRoleController.class,
        SellerMerchantApplicationController.class,
        SellerMerchantSecurityConfigurer.class,
        SellerIdentitySecurityConfigurer.class,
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
    private SellerBusinessMerchantApplicationCommandService businessCommandService;

    @MockitoBean
    private SellerBusinessMerchantApplicationQueryService businessQueryService;

    @MockitoBean
    private MerchantMemberModelAssembler memberModelAssembler;

    @MockitoBean
    private AccessInvitationModelAssembler invitationModelAssembler;

    @MockitoBean
    private MerchantModelAssembler merchantModelAssembler;

    @MockitoBean
    private C2CApplicationAssembler c2CApplicationAssembler;

    @MockitoBean
    private BusinessMerchantApplicationAssembler businessMerchantApplicationAssembler;

    @MockitoBean
    private SellerIdentityAdminCommandService identityAdminCommandService;

    @MockitoBean
    private SellerIdentityAdminQueryService identityAdminQueryService;

    @MockitoBean
    private SellerMerchantRoleModelAssembler roleModelAssembler;

    @Test
    void onboardingAndSessionInvitationEndpointsAllowAuthenticatedUserWhileMerchantStaffEndpointsRequireAuthorities() throws Exception {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        MerchantMemberResponse memberResponse = new MerchantMemberResponse(
                "mem-1", "mer-1", "plat-1", "STAFF", "ACTIVE", "owner-1", null, now, now, now, 1L
        );
        when(commandService.acceptInvitationByToken(new AcceptMerchantInvitationRequest("inv-1", null)))
                .thenReturn(memberResponse);
        when(memberModelAssembler.toModel(memberResponse)).thenReturn(EntityModel.of(memberResponse));

        Authentication onboardingAuth = onboardingAuthentication("plat-1");
        RequestPostProcessor withOnboardingAuth = withAuthentication(onboardingAuth);

        mockMvc.perform(get("/api/v1/merchants")
                        .with(withOnboardingAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.get-merchant-onboarding.href").exists());

        mockMvc.perform(get("/api/v1/onboarding")
                        .with(withOnboardingAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.get-application.href").exists());

        mockMvc.perform(get("/api/v1/onboarding/applications")
                        .with(withOnboardingAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.get-b2c-application.href").exists())
                .andExpect(jsonPath("$._links.get-c2c-application.href").exists());

        mockMvc.perform(post("/api/v1/identity/session/access-invitations/inv-1/acceptance")
                        .with(withOnboardingAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value("mem-1"));

        String invitePayload = """
                {
                  "targetUserId": "plat-2",
                  "role": "STAFF"
                }
                """;
        mockMvc.perform(post("/api/v1/merchants/mer-1/access-invitations")
                        .with(withOnboardingAuth)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invitePayload))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/merchants/mer-1/members/mem-1")
                        .with(withOnboardingAuth))
                .andExpect(status().isForbidden());

        List<MerchantInvitationResponse> invitations = List.of(
                new MerchantInvitationResponse(
                        "mem-9", "mer-2", "Acme Store", "THIRD_PARTY",
                        "plat-1", "STAFF", "INVITED", "owner-2", now.plusSeconds(3600), now
                )
        );
        when(queryService.listMyPendingInvitations()).thenReturn(invitations);
        when(invitationModelAssembler.listAccessInvitationsModel(invitations))
                .thenReturn(CollectionModel.of(List.of(EntityModel.of(invitations.getFirst()))));

        mockMvc.perform(get("/api/v1/identity/session/access-invitations")
                        .with(withOnboardingAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.merchantInvitationResponseList[0].memberId").value("mem-9"));

        mockMvc.perform(get("/api/v1/merchants/mer-1/roles")
                        .with(withOnboardingAuth))
                .andExpect(status().isForbidden());
    }

    @Test
    void roleAndMemberEndpointsAllowScopedAuthorities() throws Exception {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Authentication scopedAdmin = merchantAuthentication(
                "plat-admin",
                "mer-1",
                Set.of("ROLE_READ", "ROLE_WRITE", "ACCESS_ASSIGNMENT_READ")
        );
        RequestPostProcessor withAdminAuth = withAuthentication(scopedAdmin);
        List<RoleResponse> roles = List.of(
                new RoleResponse("MERCHANT_ADMIN", "Merchant Admin", "Owner", "SYSTEM", true, true, Set.of("ROLE_READ"))
        );
        Page<RoleResponse> rolePage = new PageImpl<>(roles, PageRequest.of(0, 50), roles.size());
        when(identityAdminQueryService.listRoles("", 0, 50)).thenReturn(rolePage);
        when(roleModelAssembler.listRolesModel(rolePage, "mer-1", "", 0, 50))
                .thenReturn(PagedModel.of(
                        List.of(EntityModel.of(roles.getFirst())),
                        new PagedModel.PageMetadata(50, 0, roles.size())
                ));

        mockMvc.perform(get("/api/v1/merchants/mer-1/roles")
                        .with(withAdminAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.roleResponseList[0].code").value("MERCHANT_ADMIN"));

        MerchantMemberResponse member = new MerchantMemberResponse(
                "mem-1", "mer-1", "plat-admin", "MERCHANT_ADMIN", "ACTIVE", "owner-1", null, now, now, now, 1L
        );
        when(queryService.getMember("mer-1", "mem-1")).thenReturn(Optional.of(member));
        when(memberModelAssembler.toModel(member)).thenReturn(EntityModel.of(member));

        mockMvc.perform(get("/api/v1/merchants/mer-1/members/mem-1")
                        .with(withAdminAuth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value("mem-1"));
    }

    private static Authentication merchantAuthentication(
            String platformUserId,
            String merchantId,
            Set<String> authorities
    ) {
        AuthenticatedActor actor = new AuthenticatedActor(
                platformUserId,
                "http://localhost:9000",
                "sub-" + platformUserId,
                "admin@grab.test",
                Set.of("MERCHANT_ADMIN"),
                authorities,
                new AccessContext("assign-1", "merchant.account", merchantId),
                1L
        );
        SellerSecurityPrincipal principal = new SellerSecurityPrincipal(actor);
        return new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "seller");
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
                SellerMerchantSecurityConfigurer merchantConfigurer,
                SellerIdentitySecurityConfigurer identityConfigurer
        ) throws Exception {
            http.csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(access -> {
                        merchantConfigurer.configure(access);
                        identityConfigurer.configure(access);
                        access.anyRequest().denyAll();
                    });
            return http.build();
        }
    }
}
