package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.SellerMerchantRoleModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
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

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = {
                SellerMerchantController.class,
                SellerMerchantMemberController.class,
                SellerMerchantAccessInvitationController.class,
                SellerMerchantRoleController.class
        },
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class
        }
)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = {
        SellerMerchantController.class,
        SellerMerchantMemberController.class,
        SellerMerchantAccessInvitationController.class,
        SellerMerchantRoleController.class
})
@Import({
        MerchantModelAssembler.class,
        MerchantMemberModelAssembler.class,
        SellerMerchantRoleModelAssembler.class
})
class SellerMerchantStaffAndRoleHateoasTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerMerchantCommandService merchantCommandService;

    @MockitoBean
    private SellerMerchantQueryService merchantQueryService;

    @Test
    void thirdPartyMerchantExposesCollectionRootsAndPushesActionsDownToCollections() throws Exception {
        Instant now = Instant.parse("2026-12-15T00:00:00Z");
        MerchantResponse thirdParty = new MerchantResponse(
                "mer-b2c", "THIRD_PARTY", "ACTIVE", "B2C Co", "B2C Store", now, now
        );
        MerchantResponse c2c = new MerchantResponse(
                "mer-c2c", "C2C_SELLER", "ACTIVE", "C2C Co", "C2C Closet", now, now
        );
        when(merchantQueryService.getMerchant("mer-b2c", "plat-1")).thenReturn(Optional.of(thirdParty));
        when(merchantQueryService.getMerchant("mer-c2c", "plat-1")).thenReturn(Optional.of(c2c));

        RequestPostProcessor auth = withPrincipal("plat-1", "mer-b2c");

        mockMvc.perform(get("/api/v1/merchants/mer-b2c").with(auth))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants/mer-b2c"))
                .andExpect(jsonPath("$._links.list-merchant-members.href").value("http://localhost/api/v1/merchants/mer-b2c/members"))
                .andExpect(jsonPath("$._links.list-merchant-roles.href").exists())
                .andExpect(jsonPath("$._links.list-storefronts.href").value("http://localhost/api/v1/merchants/mer-b2c/storefronts"))
                .andExpect(jsonPath("$._links.create-storefront.href").value("http://localhost/api/v1/merchants/mer-b2c/storefronts"))
                .andExpect(jsonPath("$._links.get-storefront.href").exists())
                .andExpect(jsonPath("$._links.create-merchant-access-invitation").doesNotExist())
                .andExpect(jsonPath("$._links.invite-merchant-member").doesNotExist())
                .andExpect(jsonPath("$._links.create-merchant-role").doesNotExist())
                .andExpect(jsonPath("$._links.list-assignable-merchant-authorities").doesNotExist())
                .andExpect(jsonPath("$._links.list-merchants").doesNotExist());

        mockMvc.perform(get("/api/v1/merchants/mer-c2c").with(withPrincipal("plat-1", "mer-c2c")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.list-storefronts.href").value("http://localhost/api/v1/merchants/mer-c2c/storefronts"))
                .andExpect(jsonPath("$._links.list-merchant-members").doesNotExist())
                .andExpect(jsonPath("$._links.list-merchant-roles").doesNotExist());
    }

    @Test
    void membersCollectionExposesCreateAccessInvitationAndMemberItemExposesSelfRoleAndRemove() throws Exception {
        Instant now = Instant.parse("2026-12-15T00:00:00Z");
        MerchantMemberResponse activeMember = new MerchantMemberResponse(
                "mem-1", "mer-b2c", "plat-1", "owner@grab.test", "MERCHANT_ADMIN", "ACTIVE",
                "plat-1", null, now, now, now, 1L
        );
        when(merchantQueryService.listMembers("mer-b2c")).thenReturn(List.of(activeMember));
        when(merchantQueryService.getMember("mer-b2c", "mem-1")).thenReturn(Optional.of(activeMember));

        mockMvc.perform(get("/api/v1/merchants/mer-b2c/members").with(withPrincipal("plat-1", "mer-b2c")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants/mer-b2c/members"))
                .andExpect(jsonPath("$._links.create-merchant-access-invitation.href")
                        .value("http://localhost/api/v1/merchants/mer-b2c/access-invitations"))
                .andExpect(jsonPath("$._embedded.merchantMemberResponseList[0]._links.self.href")
                        .value("http://localhost/api/v1/merchants/mer-b2c/members/mem-1"))
                .andExpect(jsonPath("$._embedded.merchantMemberResponseList[0]._links.update-merchant-member-role.href")
                        .value("http://localhost/api/v1/merchants/mer-b2c/members/mem-1/role"))
                .andExpect(jsonPath("$._embedded.merchantMemberResponseList[0]._links.remove-merchant-member.href")
                        .value("http://localhost/api/v1/merchants/mer-b2c/members/mem-1"));

        mockMvc.perform(get("/api/v1/merchants/mer-b2c/members/mem-1").with(withPrincipal("plat-1", "mer-b2c")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.memberId").value("mem-1"))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants/mer-b2c/members/mem-1"))
                .andExpect(jsonPath("$._links.update-merchant-member-role.href").exists())
                .andExpect(jsonPath("$._links.remove-merchant-member.href").exists());
    }

    @Test
    void createMerchantAccessInvitationByEmailSucceedsAndInvitedRowIncludesRemoveLink() throws Exception {
        Instant now = Instant.parse("2026-12-15T00:00:00Z");
        MerchantMemberResponse invited = new MerchantMemberResponse(
                "mem-2", "mer-b2c", "plat-2", "staff@grab.test", "MERCHANT_ADMIN", "INVITED",
                "plat-1", now.plusSeconds(3600), null, now, now, 0L
        );
        when(merchantCommandService.inviteMember(
                eq("mer-b2c"), eq("plat-1"), eq("merchant.account"), eq("mer-b2c"), any()
        )).thenReturn(invited);

        String body = """
                {
                  "email": "staff@grab.test",
                  "role": "MERCHANT_ADMIN"
                }
                """;
        mockMvc.perform(post("/api/v1/merchants/mer-b2c/access-invitations")
                        .with(withPrincipal("plat-1", "mer-b2c"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "http://localhost/api/v1/merchants/mer-b2c/members/mem-2"))
                .andExpect(jsonPath("$.email").value("staff@grab.test"))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants/mer-b2c/members/mem-2"))
                .andExpect(jsonPath("$._links.remove-merchant-member.href").exists())
                .andExpect(jsonPath("$._links.accept-merchant-member-invitation").doesNotExist());

        String invalidBody = """
                {
                  "role": "STAFF"
                }
                """;
        mockMvc.perform(post("/api/v1/merchants/mer-b2c/access-invitations")
                        .with(withPrincipal("plat-1", "mer-b2c"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest());
    }

    @Test
    void systemRoleOmitsAuthorityMutationLinksWhileCustomRoleIncludesThem() throws Exception {
        RoleResponse systemRole = new RoleResponse(
                "MERCHANT_ADMIN", "Merchant Admin", "Full store access", "SYSTEM", true, true, Set.of("ROLE_READ")
        );
        RoleResponse customRole = new RoleResponse(
                "CATALOG_EDITOR", "Catalog Editor", "Manages products", "CUSTOM", true, true, Set.of("PRODUCT_WRITE")
        );
        when(merchantQueryService.listRoles("mer-b2c", "", 0, 50, "merchant.account", "mer-b2c")).thenReturn(
                new PageImpl<>(List.of(systemRole, customRole), PageRequest.of(0, 50), 2)
        );

        mockMvc.perform(get("/api/v1/merchants/mer-b2c/roles")
                        .with(withPrincipal("plat-1", "mer-b2c")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(50))
                .andExpect(jsonPath("$.page.totalElements").value(2))
                .andExpect(jsonPath("$.page.totalPages").value(1))
                .andExpect(jsonPath("$.page.number").value(0))
                .andExpect(jsonPath("$._links.create-merchant-role.href").exists())
                .andExpect(jsonPath("$._links.list-assignable-merchant-authorities.href").exists())
                .andExpect(jsonPath("$._embedded.roleResponseList[0]._links.update-merchant-role").doesNotExist())
                .andExpect(jsonPath("$._embedded.roleResponseList[0]._links.remove-merchant-role").doesNotExist())
                .andExpect(jsonPath("$._embedded.roleResponseList[1]._links.update-merchant-role.href").exists())
                .andExpect(jsonPath("$._embedded.roleResponseList[1]._links.remove-merchant-role.href").exists());
    }

    @Test
    void listRolesReturnsPagedMetadataAndNavigationLinksWhenFilteredAndPaginated() throws Exception {
        RoleResponse customRole = new RoleResponse(
                "CATALOG_EDITOR", "Catalog Editor", "Manages products", "CUSTOM", true, true, Set.of("PRODUCT_WRITE")
        );
        when(merchantQueryService.listRoles("mer-b2c", "catalog", 1, 5, "merchant.account", "mer-b2c")).thenReturn(
                new PageImpl<>(List.of(customRole), PageRequest.of(1, 5), 12)
        );

        mockMvc.perform(get("/api/v1/merchants/mer-b2c/roles")
                        .param("name", "catalog")
                        .param("page", "1")
                        .param("size", "5")
                        .with(withPrincipal("plat-1", "mer-b2c")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(5))
                .andExpect(jsonPath("$.page.totalElements").value(12))
                .andExpect(jsonPath("$.page.totalPages").value(3))
                .andExpect(jsonPath("$.page.number").value(1))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants/mer-b2c/roles?name=catalog&page=1&size=5"))
                .andExpect(jsonPath("$._links.prev.href").value("http://localhost/api/v1/merchants/mer-b2c/roles?name=catalog&page=0&size=5"))
                .andExpect(jsonPath("$._links.next.href").value("http://localhost/api/v1/merchants/mer-b2c/roles?name=catalog&page=2&size=5"));
    }

    @Test
    void updateAndRemoveRole_validRequests_returnExpectedResponses() throws Exception {
        RoleResponse updated = new RoleResponse(
                "CATALOG_EDITOR", "Catalog Editor V2", "Updated", "CUSTOM", false, true, Set.of("CATALOG_READ")
        );
        when(merchantCommandService.updateRole(
                eq("mer-b2c"), eq("CATALOG_EDITOR"), any(), eq("merchant.account"), eq("mer-b2c")
        )).thenReturn(updated);

        String updateBody = """
                {
                  "name": "Catalog Editor V2",
                  "description": "Updated",
                  "active": false,
                  "authorityCodes": ["CATALOG_READ"]
                }
                """;
        mockMvc.perform(put("/api/v1/merchants/mer-b2c/roles/CATALOG_EDITOR")
                        .with(withPrincipal("plat-1", "mer-b2c"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateBody))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Catalog Editor V2"))
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$._links.update-merchant-role.href")
                        .value("http://localhost/api/v1/merchants/mer-b2c/roles/CATALOG_EDITOR"))
                .andExpect(jsonPath("$._links.remove-merchant-role.href")
                        .value("http://localhost/api/v1/merchants/mer-b2c/roles/CATALOG_EDITOR"));

        mockMvc.perform(delete("/api/v1/merchants/mer-b2c/roles/CATALOG_EDITOR")
                        .with(withPrincipal("plat-1", "mer-b2c")))
                .andExpect(status().isNoContent());
    }

    private static RequestPostProcessor withPrincipal(String userId, String merchantId) {
        AuthenticatedActor actor = new AuthenticatedActor(
                userId,
                "http://localhost:9000",
                "sub-" + userId,
                "owner@grab.test",
                Set.of("MERCHANT_ADMIN"),
                Set.of("ROLE_READ", "ROLE_WRITE"),
                new AccessContext("assign-1", "merchant.account", merchantId),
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
