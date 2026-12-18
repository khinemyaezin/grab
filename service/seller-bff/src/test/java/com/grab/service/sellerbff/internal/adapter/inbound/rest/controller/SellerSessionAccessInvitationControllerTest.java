package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessInvitationModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.AcceptMerchantInvitationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.oauth2.client.OAuth2ClientAutoConfiguration;
import org.springframework.boot.autoconfigure.security.oauth2.client.servlet.OAuth2ClientWebSecurityAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = SellerSessionAccessInvitationController.class,
        excludeAutoConfiguration = {
                OAuth2ClientAutoConfiguration.class,
                OAuth2ClientWebSecurityAutoConfiguration.class
        }
)
@AutoConfigureMockMvc(addFilters = false)
@ContextConfiguration(classes = SellerSessionAccessInvitationController.class)
@Import({
        AccessInvitationModelAssembler.class,
        MerchantMemberModelAssembler.class
})
class SellerSessionAccessInvitationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SellerMerchantCommandService commandService;

    @MockitoBean
    private SellerMerchantQueryService queryService;

    @Test
    void listAccessInvitationsIncludesAcceptanceLinksAndAcceptsByTokenOrId() throws Exception {
        Instant now = Instant.parse("2026-12-16T00:00:00Z");
        MerchantInvitationResponse pending = new MerchantInvitationResponse(
                "inv-1", "mer-1", "Fresh Mart", "THIRD_PARTY", "plat-2", "OPERATOR", "INVITED",
                "plat-1", now.plusSeconds(3600), now
        );
        when(queryService.listMyPendingInvitations()).thenReturn(List.of(pending));

        mockMvc.perform(get("/api/v1/identity/session/access-invitations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/identity/session/access-invitations"))
                .andExpect(jsonPath("$._links.accept-access-invitation-by-token.href")
                        .value("http://localhost/api/v1/identity/session/access-invitations/acceptance"))
                .andExpect(jsonPath("$._embedded.merchantInvitationResponseList[0]._links.accept-access-invitation.href")
                        .value("http://localhost/api/v1/identity/session/access-invitations/inv-1/acceptance"));

        MerchantMemberResponse active = new MerchantMemberResponse(
                "mem-2", "mer-1", "plat-2", "staff@grab.test", "OPERATOR", "ACTIVE",
                "plat-1", null, now, now, now, 1L
        );
        when(commandService.acceptInvitationByToken(any())).thenReturn(active);

        mockMvc.perform(post("/api/v1/identity/session/access-invitations/acceptance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "acceptanceToken": "secret-token-123"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.role").value("OPERATOR"))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants/mer-1/members/mem-2"));

        when(commandService.acceptInvitationByToken(eq(new AcceptMerchantInvitationRequest("inv-1", null))))
                .thenReturn(active);

        mockMvc.perform(post("/api/v1/identity/session/access-invitations/inv-1/acceptance"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$._links.self.href").value("http://localhost/api/v1/merchants/mer-1/members/mem-2"));

        mockMvc.perform(post("/api/v1/identity/session/access-invitations/acceptance")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
