package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessContextModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessInvitationModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.BusinessMerchantApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.C2CApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.CurrentUserProfileModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantApplicationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerOidcAuthController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerSessionAccessInvitationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerSessionController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerAccessContextCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcProperties;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerAccessContextQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerOidcAuthQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProfileQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {
                SellerApiRootController.class,
                SellerAuthRootController.class,
                SellerMerchantRootController.class,
                SellerOnboardingRootController.class,
                SellerSessionController.class,
                SellerSessionAccessInvitationController.class,
                SellerOidcAuthController.class,
                SellerMerchantApplicationController.class
        },
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class
        }
)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {
        SellerApiRootController.class,
        SellerAuthRootController.class,
        SellerMerchantRootController.class,
        SellerOnboardingRootController.class,
        SellerSessionController.class,
        SellerSessionAccessInvitationController.class,
        SellerOidcAuthController.class,
        SellerMerchantApplicationController.class,
        SellerAuthApiLinks.class
})
@Import({
        CurrentUserProfileModelAssembler.class,
        AccessContextModelAssembler.class,
        AccessInvitationModelAssembler.class,
        MerchantModelAssembler.class,
        MerchantMemberModelAssembler.class,
        BusinessMerchantApplicationAssembler.class,
        C2CApplicationAssembler.class
})
class SellerResourceTreeHateoasTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerProfileQueryService profileQueryService;

    @MockitoBean
    private SellerAccessContextQueryService accessContextQueryService;

    @MockitoBean
    private SellerAccessContextCommandService accessContextCommandService;

    @MockitoBean
    private SellerOidcAuthQueryService oidcAuthQueryService;

    @MockitoBean
    private SellerOidcAuthCommandService oidcAuthCommandService;

    @MockitoBean
    private SellerMerchantCommandService merchantCommandService;

    @MockitoBean
    private SellerMerchantQueryService merchantQueryService;

    @MockitoBean
    private SellerC2CApplicationCommandService c2CApplicationCommandService;

    @MockitoBean
    private SellerC2CApplicationQueryService c2CApplicationQueryService;

    @MockitoBean
    private SellerBusinessMerchantApplicationCommandService businessCommandService;

    @MockitoBean
    private SellerBusinessMerchantApplicationQueryService businessQueryService;

    @MockitoBean
    private SellerOidcProperties sellerOidcProperties;

    @Test
    void apiRootAndIdentitySessionResourceTreeExposeExpectedLinks() throws Exception {
        when(sellerOidcProperties.browserLoginUrl()).thenReturn("http://localhost:8080/oauth2/authorization/seller");

        mockMvc.perform(get("/api/v1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1"))
                .andExpect(jsonPath("$._links.get-auth-root.href").value("http://localhost/api/v1/identity"))
                .andExpect(jsonPath("$._links.get-merchant-root.href").value("http://localhost/api/v1/merchants"))
                .andExpect(jsonPath("$._links.get-identity-root").doesNotExist());

        mockMvc.perform(get("/api/v1/identity"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/identity"))
                .andExpect(jsonPath("$._links.get-session.href").value("http://localhost/api/v1/identity/session"))
                .andExpect(jsonPath("$._links.login.href").value("http://localhost:8080/oauth2/authorization/seller"))
                .andExpect(jsonPath("$._links.register.href").value("http://localhost/api/v1/identity/auth/register"))
                .andExpect(jsonPath("$._links.get-csrf-token.href").value("http://localhost/api/v1/identity/auth/csrf"))
                .andExpect(jsonPath("$._links.logout").doesNotExist())
                .andExpect(jsonPath("$._links.list-access-contexts").doesNotExist())
                .andExpect(jsonPath("$._links.get-profile").doesNotExist());

        CurrentUserProfileResponse profile = new CurrentUserProfileResponse(
                "plat-1", "owner@grab.test", "ACTIVE", "2026-12-17T00:00:00Z",
                List.of("MERCHANT_ADMIN"), List.of(), "THIRD_PARTY", List.of(), null
        );
        when(profileQueryService.getProfile(any())).thenReturn(Optional.of(profile));

        mockMvc.perform(get("/api/v1/identity/session").with(withPrincipal("plat-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/identity/session"))
                .andExpect(jsonPath("$._links.logout.href").value("http://localhost/api/v1/identity/auth/logout"))
                .andExpect(jsonPath("$._links.list-access-assignments.href")
                        .value("http://localhost/api/v1/identity/session/access-assignments"))
                .andExpect(jsonPath("$._links.list-access-invitations.href")
                        .value("http://localhost/api/v1/identity/session/access-invitations"))
                .andExpect(jsonPath("$._links.switch-context").doesNotExist());

        AccessContextResponse assignment = new AccessContextResponse(
                "assign-1", Set.of("MERCHANT_ADMIN"), "merchant.account", "mer-1", null, "B2C Store", "Merchant Admin"
        );
        when(accessContextQueryService.listContexts(any())).thenReturn(List.of(assignment));

        mockMvc.perform(get("/api/v1/identity/session/access-assignments").with(withPrincipal("plat-1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href")
                        .value("http://localhost/api/v1/identity/session/access-assignments"))
                .andExpect(jsonPath("$._links.switch-context.href")
                        .value("http://localhost/api/v1/identity/session/access-assignments/selection"))
                .andExpect(jsonPath("$._links.select-context.href")
                        .value("http://localhost/api/v1/identity/session/access-assignments/{assignmentId}/selection"))
                .andExpect(jsonPath("$._embedded.accessContextResponseList[0]._links.select-context.href")
                        .value("http://localhost/api/v1/identity/session/access-assignments/assign-1/selection"));
    }

    @Test
    void merchantRootAndOnboardingResourceTreeExposeExpectedLinks() throws Exception {
        mockMvc.perform(get("/api/v1/merchants"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants"))
                .andExpect(jsonPath("$._links.get-merchant-onboarding.href").value("http://localhost/api/v1/onboarding"))
                .andExpect(jsonPath("$._links.get-merchant.href").value("http://localhost/api/v1/merchants/{merchantId}"))
                .andExpect(jsonPath("$._links.get-merchant-member.href")
                        .value("http://localhost/api/v1/merchants/{merchantId}/members/{memberId}"))
                .andExpect(jsonPath("$._links.list-merchants").doesNotExist())
                .andExpect(jsonPath("$._links.list-storefronts").doesNotExist())
                .andExpect(jsonPath("$._links.list-merchant-members").doesNotExist())
                .andExpect(jsonPath("$._links.list-merchant-roles").doesNotExist())
                .andExpect(jsonPath("$._links.list-my-merchant-invitations").doesNotExist())
                .andExpect(jsonPath("$._links.create-c2c-application").doesNotExist());

        mockMvc.perform(get("/api/v1/onboarding"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/onboarding"))
                .andExpect(jsonPath("$._links.get-application.href").value("http://localhost/api/v1/onboarding/applications"));

        mockMvc.perform(get("/api/v1/onboarding/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/onboarding/applications"))
                .andExpect(jsonPath("$._links.get-b2c-application.href").value("http://localhost/api/v1/onboarding/applications/b2c"))
                .andExpect(jsonPath("$._links.get-c2c-application.href").value("http://localhost/api/v1/onboarding/applications/c2c"))
                .andExpect(jsonPath("$._links.create-b2c-application.href").value("http://localhost/api/v1/onboarding/applications/b2c"))
                .andExpect(jsonPath("$._links.create-c2c-application.href").value("http://localhost/api/v1/onboarding/applications/c2c"));

        Instant now = Instant.parse("2026-12-17T00:00:00Z");
        MerchantResponse draftB2c = new MerchantResponse(
                "mer-draft", "THIRD_PARTY", "DRAFT", null, "Draft Shop", now, now
        );
        when(businessCommandService.startBusinessApplication(eq("plat-1"), any())).thenReturn(draftB2c);

        mockMvc.perform(post("/api/v1/onboarding/applications/b2c")
                        .with(withPrincipal("plat-1"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Draft Shop",
                                  "primaryMarketCountryCode": "SG"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$._links.update-merchant.href").value("http://localhost/api/v1/merchants/mer-draft"))
                .andExpect(jsonPath("$._links.submit-application.href").value("http://localhost/api/v1/onboarding/applications"));
    }

    private static RequestPostProcessor withPrincipal(String userId) {
        AuthenticatedActor actor = new AuthenticatedActor(
                userId,
                "http://localhost:9000",
                "sub-" + userId,
                "owner@grab.test",
                Set.of("MERCHANT_ADMIN"),
                Set.of(),
                new AccessContext("assign-1", "merchant.account", "mer-1"),
                1L
        );
        SellerSecurityPrincipal principal = new SellerSecurityPrincipal(actor);
        Authentication auth = new OAuth2AuthenticationToken(principal, principal.getAuthorities(), "seller");
        return request -> {
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            request.getSession(true).setAttribute(
                    HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                    context
            );
            request.setUserPrincipal(auth);
            return request;
        };
    }
}
