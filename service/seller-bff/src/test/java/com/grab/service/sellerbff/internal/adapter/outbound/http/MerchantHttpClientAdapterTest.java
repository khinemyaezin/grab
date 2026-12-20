package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.grab.service.contract.http.account.merchant.BusinessMerchantApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.C2CApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.InviteMemberHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.MerchantHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.BusinessMerchantApplicationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.C2CApplicationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.InviteMemberRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantInvitationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RolePageOutboundResult;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MerchantHttpClientAdapterTest {

    @Test
    void findMyApplicationByIdAndFindMerchantByIdCallDedicatedEndpoints() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        MerchantHttpClientAdapter adapter = createAdapter(captured, """
                {
                  "merchantId": "mer-1",
                  "businessType": "C2C",
                  "status": "DRAFT",
                  "legalName": "Legal Co",
                  "displayName": "Display Co",
                  "createdAt": "2026-12-13T00:00:00Z",
                  "updatedAt": "2026-12-13T00:00:00Z"
                }
                """);

        Optional<MerchantOutboundResult> applicantResult = adapter.findMyApplicationById("mer-1");
        assertThat(applicantResult).isPresent();
        ClientRequest applicantReq = captured.get();
        assertThat(applicantReq.method()).isEqualTo(HttpMethod.GET);
        URI applicantUri = applicantReq.url();
        assertThat(applicantUri.getPath()).isEqualTo("/internal/v1/merchants/applications/me/mer-1");

        Optional<MerchantOutboundResult> scopedResult = adapter.findMerchantById("mer-1", "plat-1");
        assertThat(scopedResult).isPresent();
        ClientRequest scopedReq = captured.get();
        assertThat(scopedReq.method()).isEqualTo(HttpMethod.GET);
        URI scopedUri = scopedReq.url();
        assertThat(scopedUri.getPath()).isEqualTo("/internal/v1/merchants/mer-1");
    }

    @Test
    void onboardingCallsUseSelfServiceEndpointsWithoutCallerUserQueryParams() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        MerchantHttpClientAdapter adapter = createAdapter(captured, """
                {
                  "merchantId": "mer-1",
                  "businessType": "C2C",
                  "status": "PENDING_REVIEW",
                  "legalName": "Legal Co",
                  "displayName": "Display Co",
                  "createdAt": "2026-12-13T00:00:00Z",
                  "updatedAt": "2026-12-13T00:00:00Z"
                }
                """);

        adapter.submitApplication("mer-1", "plat-1");
        ClientRequest submitReq = captured.get();
        URI submitUri = submitReq.url();
        assertThat(submitReq.method()).isEqualTo(HttpMethod.POST);
        assertThat(submitUri.getPath()).isEqualTo("/internal/v1/merchants/mer-1/submit");
        assertThat(submitUri.getQuery()).isNull();

        adapter.acceptInvitation("mer-1", "mem-1", "plat-1");
        ClientRequest acceptReq = captured.get();
        URI acceptUri = acceptReq.url();
        assertThat(acceptReq.method()).isEqualTo(HttpMethod.POST);
        assertThat(acceptUri.getPath()).isEqualTo("/internal/v1/merchants/mer-1/members/mem-1/accept");
        assertThat(acceptUri.getQuery()).isNull();

        adapter.getC2CApplication("plat-1");
        ClientRequest c2cReq = captured.get();
        URI c2cUri = c2cReq.url();
        assertThat(c2cReq.method()).isEqualTo(HttpMethod.GET);
        assertThat(c2cUri.getPath()).isEqualTo("/internal/v1/merchants/applications/c2c/me");

        adapter.getBusinessApplication("plat-1");
        ClientRequest businessReq = captured.get();
        URI businessUri = businessReq.url();
        assertThat(businessReq.method()).isEqualTo(HttpMethod.GET);
        assertThat(businessUri.getPath()).isEqualTo("/internal/v1/merchants/applications/business/me");
    }

    @Test
    void listMyMerchantsCallsSelfEndpoint() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        MerchantHttpClientAdapter adapter = createAdapter(captured, """
                [
                  {
                    "merchantId": "mer-1",
                    "businessType": "C2C",
                    "status": "DRAFT",
                    "legalName": "Legal Co",
                    "displayName": "Display Co",
                    "createdAt": "2026-12-13T00:00:00Z",
                    "updatedAt": "2026-12-13T00:00:00Z"
                  }
                ]
                """);

        List<MerchantOutboundResult> results = adapter.listMyMerchants("plat-1");

        assertThat(results).hasSize(1);
        ClientRequest req = captured.get();
        URI uri = req.url();
        assertThat(req.method()).isEqualTo(HttpMethod.GET);
        assertThat(uri.getPath()).isEqualTo("/internal/v1/merchants/me");
    }

    @Test
    void listMyPendingInvitationsAndInviteMemberByEmailUseDedicatedContracts() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        MerchantHttpClientAdapter adapter = createAdapter(captured, """
                [
                  {
                    "memberId": "mem-9",
                    "merchantId": "mer-9",
                    "merchantDisplayName": "Store 9",
                    "merchantType": "THIRD_PARTY",
                    "userId": "plat-1",
                    "role": "STAFF",
                    "status": "INVITED",
                    "invitedBy": "owner-9",
                    "invitationExpiresAt": "2026-12-20T00:00:00Z",
                    "createdAt": "2026-12-15T00:00:00Z"
                  }
                ]
                """);

        List<MerchantInvitationOutboundResult> invitations = adapter.listMyPendingInvitations();
        assertThat(invitations).hasSize(1);
        assertThat(captured.get().method()).isEqualTo(HttpMethod.GET);
        assertThat(captured.get().url().getPath()).isEqualTo("/internal/v1/merchants/invitations/me");

        AtomicReference<ClientRequest> inviteCaptured = new AtomicReference<>();
        MerchantHttpClientAdapter inviteAdapter = createAdapter(inviteCaptured, """
                {
                  "memberId": "mem-1",
                  "merchantId": "mer-1",
                  "userId": "plat-1",
                  "email": "staff@grab.test",
                  "role": "STAFF",
                  "status": "INVITED",
                  "invitedBy": "owner-1",
                  "invitationExpiresAt": null,
                  "joinedAt": null,
                  "createdAt": "2026-12-13T00:00:00Z",
                  "updatedAt": "2026-12-13T00:00:00Z",
                  "version": 0
                }
                """);
        MerchantMemberOutboundResult invited = inviteAdapter.inviteMember(
                new InviteMemberRecord("mer-1", "owner-1", null, "staff@grab.test", "STAFF", null, "merchant.account", "mer-1")
        );
        assertThat(invited.memberId()).isEqualTo("mem-1");
        assertThat(inviteCaptured.get().method()).isEqualTo(HttpMethod.POST);
        assertThat(inviteCaptured.get().url().getPath()).isEqualTo("/internal/v1/merchants/mer-1/members");

        AtomicReference<ClientRequest> acceptCaptured = new AtomicReference<>();
        MerchantHttpClientAdapter acceptAdapter = createAdapter(acceptCaptured, """
                {
                  "memberId": "mem-2",
                  "merchantId": "mer-1",
                  "userId": "plat-2",
                  "email": "staff@grab.test",
                  "role": "STAFF",
                  "status": "ACTIVE",
                  "invitedBy": "owner-1",
                  "invitationExpiresAt": null,
                  "joinedAt": "2026-12-16T00:00:00Z",
                  "createdAt": "2026-12-16T00:00:00Z",
                  "updatedAt": "2026-12-16T00:00:00Z",
                  "version": 1
                }
                """);
        MerchantMemberOutboundResult accepted = acceptAdapter.acceptInvitationByToken(null, "tok-abc");
        assertThat(accepted.status()).isEqualTo("ACTIVE");
        assertThat(acceptCaptured.get().method()).isEqualTo(HttpMethod.POST);
        assertThat(acceptCaptured.get().url().getPath()).isEqualTo("/internal/v1/merchants/invitations/accept");
    }

    @Test
    void listAndRemoveMerchantRolesForwardScopeQueryParams() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        MerchantHttpClientAdapter adapter = createAdapter(captured, """
                {
                  "content": [],
                  "page": 0,
                  "size": 20,
                  "totalElements": 0
                }
                """);

        RolePageOutboundResult listed = adapter.listRoles("mer-1", "cash", 0, 20, "merchant.account", "mer-1");
        assertThat(listed.content()).isEmpty();
        assertThat(captured.get().method()).isEqualTo(HttpMethod.GET);
        assertThat(captured.get().url().getPath()).isEqualTo("/internal/v1/merchants/mer-1/roles");
        assertThat(captured.get().url().getQuery()).contains("scopeKey=merchant.account").contains("scopeId=mer-1");

        adapter.removeRole("mer-1", "CASHIER", "merchant.account", "mer-1");
        assertThat(captured.get().method()).isEqualTo(HttpMethod.DELETE);
        assertThat(captured.get().url().getPath()).isEqualTo("/internal/v1/merchants/mer-1/roles/CASHIER");
        assertThat(captured.get().url().getQuery()).contains("scopeKey=merchant.account").contains("scopeId=mer-1");
    }

    private static MerchantHttpClientAdapter createAdapter(AtomicReference<ClientRequest> captured, String jsonBody) {
        ExchangeFunction exchangeFunction = request -> {
            captured.set(request);
            ClientResponse response = ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(jsonBody)
                    .build();
            return Mono.just(response);
        };
        WebClient webClient = WebClient.builder()
                .baseUrl("http://account-service:8081")
                .exchangeFunction(exchangeFunction)
                .build();
        WebClientExecutor executor = new WebClientExecutor();
        MerchantHttpClientMapper mapper = mock(MerchantHttpClientMapper.class);
        Instant now = Instant.parse("2026-12-13T00:00:00Z");
        MerchantInvitationOutboundResult invitationResult = new MerchantInvitationOutboundResult(
                "mem-9", "mer-9", "Store 9", "THIRD_PARTY", "plat-1", "STAFF", "INVITED", "owner-9", now, now
        );
        when(mapper.toInvitationResultList(any())).thenReturn(List.of(invitationResult));
        when(mapper.toInviteMemberRequest(any())).thenReturn(
                new InviteMemberHttpRequest("mer-1", "owner-1", null, "staff@grab.test", "STAFF", null, "merchant.account", "mer-1")
        );
        MerchantOutboundResult merchantResult = new MerchantOutboundResult(
                "mer-1", "C2C", "DRAFT", "Legal Co", "Display Co", now, now
        );
        MerchantMemberOutboundResult memberResult = new MerchantMemberOutboundResult(
                "mem-1", "mer-1", "plat-1", "STAFF", "ACTIVE", "owner-1", null, now, now, now, 1L
        );
        C2CApplicationOutboundResult c2cResult = new C2CApplicationOutboundResult(
                "mer-1", "plat-1", "C2C_SELLER", "DRAFT", "SG",
                null, "Alex Closet", null, null,
                null, null, null, null, null, null, null,
                false, true, false
        );
        BusinessMerchantApplicationOutboundResult businessResult = new BusinessMerchantApplicationOutboundResult(
                "mer-1", "plat-1", "THIRD_PARTY", "DRAFT", "SG",
                null, "Biz", null, null, null, null, null,
                false, true, false
        );
        when(mapper.toMerchantResult(any(MerchantHttpResponse.class))).thenReturn(merchantResult);
        when(mapper.toMerchantResultList(any())).thenReturn(List.of(merchantResult));
        when(mapper.toMemberResult(any(MemberHttpResponse.class))).thenReturn(memberResult);
        when(mapper.toC2CResult(any(C2CApplicationHttpResponse.class))).thenReturn(c2cResult);
        when(mapper.toBusinessResult(any(BusinessMerchantApplicationHttpResponse.class))).thenReturn(businessResult);
        when(mapper.toRolePageResult(any(RolePageHttpResponse.class)))
                .thenReturn(new RolePageOutboundResult(List.of(), 0, 20, 0L));
        return new MerchantHttpClientAdapter(webClient, executor, mapper);
    }
}
