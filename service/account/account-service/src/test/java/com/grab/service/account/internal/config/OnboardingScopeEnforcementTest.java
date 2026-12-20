package com.grab.service.account.internal.config;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.impl.CommonId;
import com.grab.security.adapter.config.GrabSecurityAutoConfiguration;
import com.grab.security.core.claim.GrabOidcClaims;
import com.grab.service.account.identity.internal.adapter.inbound.http.AccessAssignmentHttpAdapter;
import com.grab.service.account.identity.internal.adapter.inbound.http.IdentitySelfAccessHttpAdapter;
import com.grab.service.account.identity.internal.adapter.inbound.http.ScimUserCommandHttpAdapter;
import com.grab.service.account.identity.internal.adapter.inbound.http.ScimUserQueryHttpAdapter;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GetExternalUserHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GetUserAccessContextsHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ProvisionExternalUserHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.UpdateExternalUserStatusHttpMapper;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ChangeAccessStatusHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GrantAccessHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListAccessAssignmentsHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListAccessContextsHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ReplaceAccessHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.RevokeSessionsByScopeHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.SwitchAccessContextHttpMapper;
import com.grab.service.account.internal.adapter.inbound.http.exception.InternalHttpExceptionHandler;
import com.grab.service.account.merchant.internal.adapter.inbound.http.MerchantApplicantQueryHttpAdapter;
import com.grab.service.account.merchant.internal.adapter.inbound.http.MerchantHttpAdapter;
import com.grab.service.account.merchant.internal.adapter.inbound.http.MerchantMembershipHttpAdapter;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.AcceptMerchantMemberInvitationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeMerchantLifecycleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeMerchantMemberRoleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetC2CApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetBusinessMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetMerchantHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.InviteMerchantMemberHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantMembersHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantReviewQueueHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMyMerchantsHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMyPendingInvitationsHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.RemoveMerchantMemberHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.StartMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.SubmitMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateMerchantProfileHttpMapper;
import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.merchant.C2CApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.BusinessMerchantApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.InviteMemberHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.StartMerchantHttpRequest;
import com.grab.service.contract.http.account.merchant.UpdateMerchantProfileHttpRequest;
import com.identity.application.model.read.AccessContextResult;
import com.identity.application.model.read.ExternalUserView;
import com.identity.application.model.read.GetExternalUserQuery;
import com.identity.application.model.read.GetUserAccessContextsQuery;
import com.identity.application.model.read.ListAccessContextsQuery;
import com.identity.application.model.read.UserAccessContextsResult;
import com.merchant.application.model.read.GetC2CApplicationQuery;
import com.merchant.application.model.read.GetC2CApplicationResult;
import com.merchant.application.model.read.GetBusinessMerchantApplicationQuery;
import com.merchant.application.model.read.GetBusinessMerchantApplicationResult;
import com.merchant.application.model.read.GetMerchantQuery;
import com.merchant.application.model.read.ListMerchantReviewQueueQuery;
import com.merchant.application.model.read.ListMyMerchantsQuery;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.ChangeMerchantLifecycleCommand;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.model.write.StartMerchantApplicationCommand;
import com.merchant.application.model.write.SubmitMerchantApplicationCommand;
import com.merchant.application.model.write.UpdateMerchantProfileCommand;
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
import java.util.Set;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        MerchantApplicantQueryHttpAdapter.class,
        MerchantHttpAdapter.class,
        MerchantMembershipHttpAdapter.class,
        IdentitySelfAccessHttpAdapter.class,
        AccessAssignmentHttpAdapter.class,
        ScimUserCommandHttpAdapter.class,
        ScimUserQueryHttpAdapter.class
})
@ContextConfiguration(classes = {
        MerchantApplicantQueryHttpAdapter.class,
        MerchantHttpAdapter.class,
        MerchantMembershipHttpAdapter.class,
        IdentitySelfAccessHttpAdapter.class,
        AccessAssignmentHttpAdapter.class,
        ScimUserCommandHttpAdapter.class,
        ScimUserQueryHttpAdapter.class,
        InternalHttpExceptionHandler.class,
        AccountAuthorizationConfig.class,
        OnboardingScopeEnforcementTest.TestConfig.class
})
@ImportAutoConfiguration({AopAutoConfiguration.class, GrabSecurityAutoConfiguration.class})
class OnboardingScopeEnforcementTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean(name = "accountCommandBus")
    private CommandBus commandBus;

    @MockitoBean(name = "accountQueryBus")
    private QueryBus queryBus;

    @MockitoBean
    private StartMerchantApplicationHttpMapper startAppMapper;

    @MockitoBean
    private SubmitMerchantApplicationHttpMapper submitAppMapper;

    @MockitoBean
    private ChangeMerchantLifecycleHttpMapper lifecycleMapper;

    @MockitoBean
    private UpdateMerchantProfileHttpMapper updateProfileMapper;

    @MockitoBean
    private GetMerchantHttpMapper getMerchantMapper;

    @MockitoBean
    private ListMerchantReviewQueueHttpMapper listReviewQueueMapper;

    @MockitoBean
    private ListMyMerchantsHttpMapper listMyMerchantsMapper;

    @MockitoBean
    private ListMyPendingInvitationsHttpMapper listMyInvitationsMapper;

    @MockitoBean
    private GetC2CApplicationHttpMapper getC2CAppMapper;

    @MockitoBean
    private GetBusinessMerchantApplicationHttpMapper getBusinessAppMapper;

    @MockitoBean
    private InviteMerchantMemberHttpMapper inviteMemberMapper;

    @MockitoBean
    private AcceptMerchantMemberInvitationHttpMapper acceptInvitationMapper;

    @MockitoBean
    private ChangeMerchantMemberRoleHttpMapper changeRoleMapper;

    @MockitoBean
    private RemoveMerchantMemberHttpMapper removeMemberMapper;

    @MockitoBean
    private ListMerchantMembersHttpMapper listMembersMapper;

    @MockitoBean
    private GrantAccessHttpMapper grantAccessMapper;

    @MockitoBean
    private ChangeAccessStatusHttpMapper changeAccessStatusMapper;

    @MockitoBean
    private ListAccessAssignmentsHttpMapper listAssignmentsMapper;

    @MockitoBean
    private ListAccessContextsHttpMapper listContextsMapper;

    @MockitoBean
    private ReplaceAccessHttpMapper replaceAccessMapper;

    @MockitoBean
    private ProvisionExternalUserHttpMapper provisionExternalUserMapper;

    @MockitoBean
    private UpdateExternalUserStatusHttpMapper updateExternalUserStatusMapper;

    @MockitoBean
    private GetExternalUserHttpMapper getExternalUserMapper;

    @MockitoBean
    private GetUserAccessContextsHttpMapper getUserAccessContextsMapper;

    @MockitoBean
    private RevokeSessionsByScopeHttpMapper revokeSessionsMapper;

    @MockitoBean
    private SwitchAccessContextHttpMapper switchContextMapper;

    @MockitoBean
    private JwtDecoder jwtDecoder;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void unauthenticatedRequestsAreRejectedAcrossOnboardingEndpoints() throws Exception {
        mockMvc.perform(get("/internal/v1/merchants/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/v1/merchants/applications/me/mer-1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/v1/merchants/applications/c2c/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/v1/merchants/applications/business/me"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/internal/v1/identity/access/me/contexts"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onboardingWriteEndpointsDeriveApplicantFromJwtAndIgnoreSpoofedIds() throws Exception {
        StartMerchantHttpRequest normalizedStart = new StartMerchantHttpRequest("plat-1", "C2C", "My Shop", "SG");
        StartMerchantApplicationCommand startCmd = mock(StartMerchantApplicationCommand.class);
        MerchantAccountResult startResult = mock(MerchantAccountResult.class);
        MerchantHttpResponse startResponse = merchantResponse("mer-1", "DRAFT");
        when(startAppMapper.toCommand(normalizedStart)).thenReturn(startCmd);
        when(commandBus.dispatch(startCmd)).thenReturn(startResult);
        when(startAppMapper.toResponse(startResult)).thenReturn(startResponse);

        stubOnboardingToken("tok-onboard", "plat-1");
        String startPayload = """
                {
                  "applicantUserId": "victim-9",
                  "businessType": "C2C",
                  "displayName": "My Shop",
                  "primaryMarketCountryCode": "SG"
                }
                """;
        mockMvc.perform(post("/internal/v1/merchants/applications")
                        .header("Authorization", "Bearer tok-onboard")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(startPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.merchantId").value("mer-1"));
        verify(startAppMapper).toCommand(normalizedStart);

        UpdateMerchantProfileHttpRequest normalizedUpdate = new UpdateMerchantProfileHttpRequest(
                "mer-1",
                "plat-1",
                "Legal Co",
                "Display Co",
                "SG",
                "REG-1",
                "owner@grab.test",
                "+6512345678",
                "123 Street",
                null,
                "Singapore",
                null,
                "123456",
                "SG"
        );
        UpdateMerchantProfileCommand updateCmd = mock(UpdateMerchantProfileCommand.class);
        MerchantAccountResult updateResult = mock(MerchantAccountResult.class);
        when(updateProfileMapper.toCommand("mer-1", normalizedUpdate)).thenReturn(updateCmd);
        when(commandBus.dispatch(updateCmd)).thenReturn(updateResult);
        when(updateProfileMapper.toResponse(updateResult)).thenReturn(startResponse);

        String profilePayload = """
                {
                  "merchantId": "mer-other",
                  "applicantUserId": "victim-9",
                  "legalName": "Legal Co",
                  "displayName": "Display Co",
                  "registrationCountryCode": "SG",
                  "registrationNumber": "REG-1",
                  "contactEmail": "owner@grab.test",
                  "contactPhone": "+6512345678",
                  "addressLine1": "123 Street",
                  "addressCity": "Singapore",
                  "addressPostalCode": "123456",
                  "addressCountryCode": "SG"
                }
                """;
        mockMvc.perform(put("/internal/v1/merchants/mer-1/profile")
                        .header("Authorization", "Bearer tok-onboard")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profilePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchantId").value("mer-1"));

        UpdateMerchantProfileHttpRequest secondMerchantUpdate = new UpdateMerchantProfileHttpRequest(
                "mer-2",
                "plat-1",
                "Legal Co",
                "Display Co",
                "SG",
                "REG-1",
                "owner@grab.test",
                "+6512345678",
                "123 Street",
                null,
                "Singapore",
                null,
                "123456",
                "SG"
        );
        UpdateMerchantProfileCommand secondCmd = mock(UpdateMerchantProfileCommand.class);
        MerchantHttpResponse secondResponse = merchantResponse("mer-2", "DRAFT");
        when(updateProfileMapper.toCommand("mer-2", secondMerchantUpdate)).thenReturn(secondCmd);
        when(commandBus.dispatch(secondCmd)).thenReturn(updateResult);
        when(updateProfileMapper.toResponse(updateResult)).thenReturn(secondResponse);

        stubScopedToken("tok-mer1", "plat-1", "merchant.account", "mer-1");
        mockMvc.perform(put("/internal/v1/merchants/mer-2/profile")
                        .header("Authorization", "Bearer tok-mer1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(profilePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchantId").value("mer-2"));

        SubmitMerchantApplicationCommand submitCmd = mock(SubmitMerchantApplicationCommand.class);
        MerchantAccountResult submitResult = mock(MerchantAccountResult.class);
        MerchantHttpResponse submitResponse = merchantResponse("mer-1", "PENDING_REVIEW");
        when(submitAppMapper.toCommand("mer-1", "plat-1")).thenReturn(submitCmd);
        when(commandBus.dispatch(submitCmd)).thenReturn(submitResult);
        when(submitAppMapper.toResponse(submitResult)).thenReturn(submitResponse);

        mockMvc.perform(post("/internal/v1/merchants/mer-1/submit")
                        .param("applicantUserId", "victim-9")
                        .header("Authorization", "Bearer tok-onboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"));
        verify(submitAppMapper).toCommand("mer-1", "plat-1");
    }

    @Test
    void applicantReadRoutesAllowOnboardingAndNonMerchantScopesWhileScopedEndpointEnforcesScope() throws Exception {
        GetMerchantQuery applicantQuery = mock(GetMerchantQuery.class);
        MerchantAccountResult appResult = mock(MerchantAccountResult.class);
        MerchantHttpResponse appResponse = merchantResponse("mer-1", "DRAFT");
        when(getMerchantMapper.toQuery("mer-1", "plat-1", false, false)).thenReturn(applicantQuery);
        when(queryBus.dispatch(applicantQuery)).thenReturn(appResult);
        when(getMerchantMapper.toResponse(appResult)).thenReturn(appResponse);

        stubOnboardingToken("tok-onboard", "plat-1");
        mockMvc.perform(get("/internal/v1/merchants/applications/me/mer-1")
                        .header("Authorization", "Bearer tok-onboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchantId").value("mer-1"));

        ListMyMerchantsQuery myMerchantsQuery = mock(ListMyMerchantsQuery.class);
        when(listMyMerchantsMapper.toQuery("plat-1")).thenReturn(myMerchantsQuery);
        when(queryBus.dispatch(myMerchantsQuery)).thenReturn(List.of(appResult));
        when(listMyMerchantsMapper.toResponse(appResult)).thenReturn(appResponse);

        mockMvc.perform(get("/internal/v1/merchants/me")
                        .header("Authorization", "Bearer tok-onboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].merchantId").value("mer-1"));

        stubScopedToken("tok-inv", "plat-1", "inventory.fulfillment-location", "loc-1");
        mockMvc.perform(get("/internal/v1/merchants/me")
                        .header("Authorization", "Bearer tok-inv"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].merchantId").value("mer-1"));

        GetC2CApplicationQuery c2cQuery = mock(GetC2CApplicationQuery.class);
        GetC2CApplicationResult c2cResult = mock(GetC2CApplicationResult.class);
        C2CApplicationHttpResponse c2cResponse = new C2CApplicationHttpResponse(
                "mer-1", "plat-1", "C2C_SELLER", "DRAFT", "SG",
                null, "Alex Closet", null, null,
                null, null, null, null, null, null, null,
                false, true, false
        );
        when(getC2CAppMapper.toQuery("plat-1")).thenReturn(c2cQuery);
        when(queryBus.dispatch(c2cQuery)).thenReturn(c2cResult);
        when(getC2CAppMapper.toResponse(c2cResult)).thenReturn(c2cResponse);

        mockMvc.perform(get("/internal/v1/merchants/applications/c2c/me")
                        .header("Authorization", "Bearer tok-onboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchantId").value("mer-1"));

        GetBusinessMerchantApplicationQuery businessQuery = mock(GetBusinessMerchantApplicationQuery.class);
        GetBusinessMerchantApplicationResult businessResult = mock(GetBusinessMerchantApplicationResult.class);
        BusinessMerchantApplicationHttpResponse businessResponse = new BusinessMerchantApplicationHttpResponse(
                "mer-2", "plat-1", "THIRD_PARTY", "DRAFT", "SG",
                null, "Biz", null, null, null, null, null,
                false, true, false
        );
        when(getBusinessAppMapper.toQuery("plat-1")).thenReturn(businessQuery);
        when(queryBus.dispatch(businessQuery)).thenReturn(businessResult);
        when(getBusinessAppMapper.toResponse(businessResult)).thenReturn(businessResponse);

        mockMvc.perform(get("/internal/v1/merchants/applications/business/me")
                        .header("Authorization", "Bearer tok-inv"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.merchantId").value("mer-2"));

        mockMvc.perform(get("/internal/v1/merchants/mer-2")
                        .header("Authorization", "Bearer tok-onboard"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.context_missing"));

        stubScopedToken("tok-mer1", "plat-1", "merchant.account", "mer-1");
        mockMvc.perform(get("/internal/v1/merchants/mer-2")
                        .header("Authorization", "Bearer tok-mer1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        GetMerchantQuery scopedQuery = mock(GetMerchantQuery.class);
        MerchantHttpResponse scopedResponse = merchantResponse("mer-1", "ACTIVE");
        when(getMerchantMapper.toQuery("mer-1", "plat-1", false, true)).thenReturn(scopedQuery);
        when(queryBus.dispatch(scopedQuery)).thenReturn(appResult);
        when(getMerchantMapper.toResponse(appResult)).thenReturn(scopedResponse);

        mockMvc.perform(get("/internal/v1/merchants/mer-1")
                        .header("Authorization", "Bearer tok-mer1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void platformGovernanceAccessAssignmentAndScimEndpointsEnforceScopesOnly() throws Exception {
        stubScopedToken("tok-mer1-lifecycle", "plat-1", "merchant.account", "mer-1");
        mockMvc.perform(post("/internal/v1/merchants/mer-1/approve")
                        .header("Authorization", "Bearer tok-mer1-lifecycle"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));
        mockMvc.perform(get("/internal/v1/merchants/review-queue")
                        .header("Authorization", "Bearer tok-mer1-lifecycle"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        ChangeMerchantLifecycleCommand approveCmd = mock(ChangeMerchantLifecycleCommand.class);
        MerchantAccountResult activeResult = mock(MerchantAccountResult.class);
        MerchantHttpResponse activeResponse = merchantResponse("mer-1", "ACTIVE");
        when(lifecycleMapper.toCommand("mer-1", "reviewer-1", ChangeMerchantLifecycleCommand.Action.APPROVE, null))
                .thenReturn(approveCmd);
        when(commandBus.dispatch(approveCmd)).thenReturn(activeResult);
        when(lifecycleMapper.toResponse(activeResult)).thenReturn(activeResponse);

        stubScopedToken("tok-reviewer", "reviewer-1", "identity.platform", "*");
        mockMvc.perform(post("/internal/v1/merchants/mer-1/approve")
                        .param("actorId", "spoofed-actor")
                        .header("Authorization", "Bearer tok-reviewer"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
        verify(lifecycleMapper).toCommand("mer-1", "reviewer-1", ChangeMerchantLifecycleCommand.Action.APPROVE, null);

        ListMerchantReviewQueueQuery queueQuery = mock(ListMerchantReviewQueueQuery.class);
        when(listReviewQueueMapper.toQuery(null)).thenReturn(queueQuery);
        when(queryBus.dispatch(queueQuery)).thenReturn(List.of());
        mockMvc.perform(get("/internal/v1/merchants/review-queue")
                        .header("Authorization", "Bearer tok-reviewer"))
                .andExpect(status().isOk());

        stubScopedToken("tok-sf-only", "plat-1", "merchant.storefront", "sf-1");
        String assignPayload = """
                {
                  "userId": "plat-2",
                  "roleCode": "STAFF",
                  "scopeKey": "merchant.account",
                  "scopeId": "mer-1",
                  "assignedBy": "plat-1"
                }
                """;
        mockMvc.perform(post("/internal/v1/identity/access/assignments")
                        .header("Authorization", "Bearer tok-sf-only")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(assignPayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        mockMvc.perform(get("/internal/v1/identity/scim/users/by-identifier/plat-1/access-contexts"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/internal/v1/identity/scim/users/by-identifier/plat-1/access-contexts")
                        .header("Authorization", "Bearer tok-mer1-lifecycle"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.denied"));

        ExternalUserView userView = mock(ExternalUserView.class);
        CommonId userId = new CommonId("plat-1");
        GetExternalUserQuery userQuery = new GetExternalUserQuery("plat-1");
        GetUserAccessContextsQuery contextsQuery = new GetUserAccessContextsQuery(userId);
        UserAccessContextsResult contextsResult = new UserAccessContextsResult(userId, List.of());
        when(userView.userId()).thenReturn(userId);
        when(getExternalUserMapper.toQuery("plat-1")).thenReturn(userQuery);
        when(queryBus.dispatch(userQuery)).thenReturn(userView);
        when(getUserAccessContextsMapper.toQuery(userId)).thenReturn(contextsQuery);
        when(queryBus.dispatch(contextsQuery)).thenReturn(contextsResult);
        when(getUserAccessContextsMapper.toResponse(contextsResult))
                .thenReturn(new ScimAccessContextExtension(List.of()));

        stubScopedToken("tok-scim", "authorization-server", AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY, "*");
        mockMvc.perform(get("/internal/v1/identity/scim/users/by-identifier/plat-1/access-contexts")
                        .header("Authorization", "Bearer tok-scim"))
                .andExpect(status().isOk());
    }

    @Test
    void memberInvitationAcceptanceIsActorBoundWithoutScopeWhileInviteRemainsScoped() throws Exception {
        AcceptMerchantMemberInvitationCommand acceptCmd = mock(AcceptMerchantMemberInvitationCommand.class);
        MerchantMemberResult memberResult = mock(MerchantMemberResult.class);
        MemberHttpResponse memberResponse = new MemberHttpResponse(
                "mem-1",
                "mer-1",
                "plat-1",
                "STAFF",
                "ACTIVE",
                "owner-1",
                null,
                Instant.parse("2026-12-13T00:00:00Z"),
                Instant.parse("2026-12-13T00:00:00Z"),
                Instant.parse("2026-12-13T00:00:00Z"),
                1L
        );
        when(acceptInvitationMapper.toCommand("mer-1", "mem-1", "plat-1", "seller@grab.test")).thenReturn(acceptCmd);
        when(commandBus.dispatch(acceptCmd)).thenReturn(memberResult);
        when(acceptInvitationMapper.toResponse(memberResult)).thenReturn(memberResponse);

        stubOnboardingToken("tok-onboard", "plat-1");
        mockMvc.perform(post("/internal/v1/merchants/mer-1/members/mem-1/accept")
                        .param("actorUserId", "victim-9")
                        .header("Authorization", "Bearer tok-onboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value("plat-1"));
        verify(acceptInvitationMapper).toCommand("mer-1", "mem-1", "plat-1", "seller@grab.test");

        String invitePayload = """
                {
                  "merchantId": "mer-1",
                  "actorId": "plat-1",
                  "targetUserId": "plat-2",
                  "role": "STAFF"
                }
                """;
        mockMvc.perform(post("/internal/v1/merchants/mer-1/members")
                        .header("Authorization", "Bearer tok-onboard")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invitePayload))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("sec.scope.context_missing"));

        InviteMemberHttpRequest normalizedInvite = new InviteMemberHttpRequest(
                "mer-1",
                "plat-1",
                "plat-2",
                null,
                "CASHIER",
                null,
                "merchant.account",
                "mer-1"
        );
        InviteMerchantMemberCommand inviteCmd = mock(InviteMerchantMemberCommand.class);
        when(inviteMemberMapper.toCommand(normalizedInvite, Set.of())).thenReturn(inviteCmd);
        when(commandBus.dispatch(inviteCmd)).thenReturn(memberResult);
        when(inviteMemberMapper.toResponse(memberResult)).thenReturn(memberResponse);

        stubScopedToken("tok-mer1-invite", "plat-1", "merchant.account", "mer-1");
        String spoofedInvitePayload = """
                {
                  "merchantId": "mer-other",
                  "actorId": "victim-9",
                  "targetUserId": "plat-2",
                  "role": "CASHIER",
                  "scopeKey": "merchant.account",
                  "scopeId": "mer-other"
                }
                """;
        mockMvc.perform(post("/internal/v1/merchants/mer-1/members")
                        .header("Authorization", "Bearer tok-mer1-invite")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(spoofedInvitePayload))
                .andExpect(status().isCreated());
        verify(inviteMemberMapper).toCommand(normalizedInvite, Set.of());
    }

    @Test
    void selfAccessContextsEndpointAllowsAnyAuthenticatedActor() throws Exception {
        ListAccessContextsQuery selfQuery = mock(ListAccessContextsQuery.class);
        AccessContextResult contextResult = mock(AccessContextResult.class);
        AccessContextHttpResponse contextResponse = new AccessContextHttpResponse(
                "assign-1", Set.of("MERCHANT_OWNER"), "merchant.account", "mer-1", null, "Merchant 1", "Owner"
        );
        when(listContextsMapper.toQuery("plat-1")).thenReturn(selfQuery);
        when(queryBus.dispatch(selfQuery)).thenReturn(List.of(contextResult));
        when(listContextsMapper.toResponse(contextResult)).thenReturn(contextResponse);

        stubOnboardingToken("tok-onboard", "plat-1");
        mockMvc.perform(get("/internal/v1/identity/access/me/contexts")
                        .header("Authorization", "Bearer tok-onboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assignmentId").value("assign-1"));

        stubScopedToken("tok-inv", "plat-1", "inventory.fulfillment-location", "loc-1");
        mockMvc.perform(get("/internal/v1/identity/access/me/contexts")
                        .header("Authorization", "Bearer tok-inv"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].assignmentId").value("assign-1"));
    }

    private static MerchantHttpResponse merchantResponse(String merchantId, String status) {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        return new MerchantHttpResponse(
                merchantId,
                "C2C",
                status,
                "Legal Co",
                "Display Co",
                now,
                now
        );
    }

    private void stubOnboardingToken(String tokenValue, String platformUserId) {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Instant expiresAt = now.plusSeconds(600);
        Jwt jwt = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .subject("sub-" + platformUserId)
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(GrabOidcClaims.PLATFORM_USER_ID, platformUserId)
                .claim(GrabOidcClaims.EMAIL, "seller@grab.test")
                .claim(GrabOidcClaims.ONBOARDING_SCOPE, "true")
                .build();
        when(jwtDecoder.decode(tokenValue)).thenReturn(jwt);
    }

    private void stubScopedToken(String tokenValue, String platformUserId, String scopeKey, String scopeId, String... authorities) {
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        Instant expiresAt = now.plusSeconds(600);
        Jwt.Builder builder = Jwt.withTokenValue(tokenValue)
                .header("alg", "RS256")
                .subject("sub-" + platformUserId)
                .issuer("http://localhost:9000")
                .issuedAt(now)
                .expiresAt(expiresAt)
                .claim(GrabOidcClaims.PLATFORM_USER_ID, platformUserId)
                .claim(GrabOidcClaims.EMAIL, "seller@grab.test")
                .claim(GrabOidcClaims.ASSIGNMENT_ID, "assign-1")
                .claim(GrabOidcClaims.SCOPE_KEY, scopeKey)
                .claim(GrabOidcClaims.SCOPE_ID, scopeId);
        if (authorities != null && authorities.length > 0) {
            builder.claim(GrabOidcClaims.AUTHORITIES, List.of(authorities));
        }
        Jwt jwt = builder.build();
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
