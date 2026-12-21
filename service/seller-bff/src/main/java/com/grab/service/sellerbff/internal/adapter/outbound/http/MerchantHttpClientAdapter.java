package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.account.identity.AssignableAuthorityHttpResponse;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.grab.service.contract.http.account.merchant.AcceptMerchantInvitationHttpRequest;
import com.grab.service.contract.http.account.merchant.BusinessMerchantApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.C2CApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.CreateMerchantRoleHttpRequest;
import com.grab.service.contract.http.account.merchant.CreateStorefrontMediaUploadHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantInvitationHttpResponse;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.grab.service.contract.http.account.merchant.StorefrontLifecycleHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontMediaUploadHttpResponse;
import com.grab.service.contract.http.account.merchant.UpdateMerchantRoleHttpRequest;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.MerchantHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.util.UriBuilder;

import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Component
public class MerchantHttpClientAdapter implements SellerMerchantOutboundPort {

    private static final String SERVICE_NAME = "account-service";

    private final WebClient accountWebClient;
    private final WebClientExecutor executor;
    private final MerchantHttpClientMapper mapper;

    public MerchantHttpClientAdapter(
            @Qualifier("accountWebClient") WebClient accountWebClient,
            WebClientExecutor executor,
            MerchantHttpClientMapper mapper) {
        this.accountWebClient = accountWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public MerchantOutboundResult startApplication(StartApplicationRecord record) {
        MerchantHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/applications")
                        .bodyValue(mapper.toStartRequest(record))
                        .retrieve()
                        .bodyToMono(MerchantHttpResponse.class));
        return mapper.toMerchantResult(response);
    }

    @Override
    public MerchantOutboundResult submitApplication(String applicationId, String actorId) {
        MerchantHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/submit", applicationId)
                        .retrieve()
                        .bodyToMono(MerchantHttpResponse.class));
        return mapper.toMerchantResult(response);
    }

    @Override
    public Optional<MerchantOutboundResult> findMyApplicationById(String applicationId) {
        if (applicationId == null || applicationId.isBlank()) {
            return Optional.empty();
        }
        Optional<MerchantHttpResponse> response = executor.callOptional(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/applications/me/{merchantId}", applicationId)
                        .retrieve()
                        .bodyToMono(MerchantHttpResponse.class));
        return response.map(mapper::toMerchantResult);
    }

    @Override
    public Optional<MerchantOutboundResult> findMerchantById(String merchantId, String actorId) {
        if (merchantId == null || merchantId.isBlank()) {
            return Optional.empty();
        }
        Optional<MerchantHttpResponse> response = executor.callOptional(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/{merchantId}", merchantId)
                        .retrieve()
                        .bodyToMono(MerchantHttpResponse.class));
        return response.map(mapper::toMerchantResult);
    }

    @Override
    public List<MerchantOutboundResult> listMyMerchants(String actorId) {
        if (actorId == null || actorId.isBlank()) {
            return Collections.emptyList();
        }
        List<MerchantHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/me")
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<MerchantHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toMerchantResultList(responses);
    }

    @Override
    public MerchantOutboundResult updateProfile(UpdateProfileRecord record) {
        MerchantHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.put()
                        .uri("/internal/v1/merchants/{merchantId}/profile", record.merchantId())
                        .bodyValue(mapper.toUpdateProfileRequest(record))
                        .retrieve()
                        .bodyToMono(MerchantHttpResponse.class));
        return mapper.toMerchantResult(response);
    }

    @Override
    public StorefrontOutboundResult createStorefront(CreateStorefrontRecord record) {
        StorefrontHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts", record.merchantId())
                        .bodyValue(mapper.toCreateStorefrontRequest(record))
                        .retrieve()
                        .bodyToMono(StorefrontHttpResponse.class));
        return mapper.toStorefrontResult(response);
    }

    @Override
    public Optional<StorefrontOutboundResult> findStorefrontById(String merchantId, String storefrontId) {
        return executor.callOptional(SERVICE_NAME, () ->
                        accountWebClient.get()
                                .uri("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}",
                                        merchantId, storefrontId)
                                .retrieve()
                                .bodyToMono(StorefrontHttpResponse.class))
                .map(mapper::toStorefrontResult);
    }

    @Override
    public List<StorefrontOutboundResult> listStorefronts(String merchantId) {
        List<StorefrontHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts", merchantId)
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<StorefrontHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toStorefrontResultList(responses);
    }

    @Override
    public StorefrontOutboundResult updateStorefront(UpdateStorefrontRecord record) {
        StorefrontHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.patch()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}",
                                record.merchantId(), record.storefrontId())
                        .bodyValue(mapper.toUpdateStorefrontRequest(record))
                        .retrieve()
                        .bodyToMono(StorefrontHttpResponse.class));
        return mapper.toStorefrontResult(response);
    }

    @Override
    public StorefrontMediaUploadOutboundResult createStorefrontMediaUpload(CreateStorefrontMediaUploadRecord record) {
        CreateStorefrontMediaUploadHttpRequest request = mapper.toCreateStorefrontMediaUploadRequest(record);
        StorefrontMediaUploadHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}/media/uploads",
                                record.merchantId(), record.storefrontId())
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(StorefrontMediaUploadHttpResponse.class));
        return mapper.toStorefrontMediaUploadResult(response);
    }

    @Override
    public StorefrontOutboundResult activateStorefront(String merchantId, String storefrontId) {
        StorefrontHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}/activate",
                                merchantId, storefrontId)
                        .retrieve()
                        .bodyToMono(StorefrontHttpResponse.class));
        return mapper.toStorefrontResult(response);
    }

    @Override
    public StorefrontOutboundResult suspendStorefront(String merchantId, String storefrontId, String reason) {
        StorefrontLifecycleHttpRequest request = new StorefrontLifecycleHttpRequest(reason);
        StorefrontHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}/suspend",
                                merchantId, storefrontId)
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(StorefrontHttpResponse.class));
        return mapper.toStorefrontResult(response);
    }

    @Override
    public StorefrontOutboundResult reactivateStorefront(String merchantId, String storefrontId) {
        StorefrontHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}/reactivate",
                                merchantId, storefrontId)
                        .retrieve()
                        .bodyToMono(StorefrontHttpResponse.class));
        return mapper.toStorefrontResult(response);
    }

    @Override
    public StorefrontOutboundResult closeStorefront(String merchantId, String storefrontId, String reason) {
        StorefrontLifecycleHttpRequest request = new StorefrontLifecycleHttpRequest(reason);
        StorefrontHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/storefronts/{storefrontId}/close",
                                merchantId, storefrontId)
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(StorefrontHttpResponse.class));
        return mapper.toStorefrontResult(response);
    }

    @Override
    public MerchantMemberOutboundResult inviteMember(InviteMemberRecord record) {
        MemberHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/members", record.merchantId())
                        .bodyValue(mapper.toInviteMemberRequest(record))
                        .retrieve()
                        .bodyToMono(MemberHttpResponse.class));
        return mapper.toMemberResult(response);
    }

    @Override
    public MerchantMemberOutboundResult acceptInvitation(String merchantId, String memberId, String actorId) {
        MemberHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/members/{memberId}/accept", merchantId, memberId)
                        .retrieve()
                        .bodyToMono(MemberHttpResponse.class));
        return mapper.toMemberResult(response);
    }

    @Override
    public MerchantMemberOutboundResult acceptInvitationByToken(String invitationId, String acceptanceToken) {
        AcceptMerchantInvitationHttpRequest request = new AcceptMerchantInvitationHttpRequest(
                invitationId,
                acceptanceToken
        );
        MemberHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/invitations/accept")
                        .bodyValue(request)
                        .retrieve()
                        .bodyToMono(MemberHttpResponse.class));
        return mapper.toMemberResult(response);
    }

    @Override
    public MerchantMemberOutboundResult updateMemberRole(UpdateMemberRoleRecord record) {
        MemberHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.put()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/merchants/{merchantId}/members/{memberId}/role")
                                .queryParam("newRole", record.newRole())
                                .build(record.merchantId(), record.memberId()))
                        .retrieve()
                        .bodyToMono(MemberHttpResponse.class));
        return mapper.toMemberResult(response);
    }

    @Override
    public MerchantMemberOutboundResult removeMember(String merchantId, String memberId, String actorId) {
        MemberHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.delete()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/merchants/{merchantId}/members/{memberId}")
                                .build(merchantId, memberId))
                        .retrieve()
                        .bodyToMono(MemberHttpResponse.class));
        return mapper.toMemberResult(response);
    }

    @Override
    public List<MerchantMemberOutboundResult> listMembers(String merchantId) {
        List<MemberHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/{merchantId}/members", merchantId)
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<MemberHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toMemberResultList(responses);
    }

    @Override
    public List<MerchantInvitationOutboundResult> listMyPendingInvitations() {
        List<MerchantInvitationHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/invitations/me")
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<MerchantInvitationHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toInvitationResultList(responses);
    }

    @Override
    public RoleOutboundResult createRole(String merchantId, CreateRoleRecord request) {
        CreateMerchantRoleHttpRequest payload = mapper.toCreateRoleRequest(request);
        RoleItemHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/merchants/{merchantId}/roles", merchantId)
                        .bodyValue(payload)
                        .retrieve()
                        .bodyToMono(RoleItemHttpResponse.class));
        return mapper.toRoleResult(response);
    }

    @Override
    public RoleOutboundResult updateRole(String merchantId, String roleCode, UpdateRoleRecord request) {
        UpdateMerchantRoleHttpRequest payload = mapper.toUpdateRoleRequest(request);
        RoleItemHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.put()
                        .uri("/internal/v1/merchants/{merchantId}/roles/{roleCode}", merchantId, roleCode)
                        .bodyValue(payload)
                        .retrieve()
                        .bodyToMono(RoleItemHttpResponse.class));
        return mapper.toRoleResult(response);
    }

    @Override
    public void removeRole(String merchantId, String roleCode, String scopeKey, String scopeId) {
        executor.run(SERVICE_NAME, () ->
                accountWebClient.delete()
                        .uri(uriBuilder -> {
                            UriBuilder builder = uriBuilder.path("/internal/v1/merchants/{merchantId}/roles/{roleCode}");
                            if (scopeKey != null && !scopeKey.isBlank()) {
                                builder.queryParam("scopeKey", scopeKey.trim());
                            }
                            if (scopeId != null && !scopeId.isBlank()) {
                                builder.queryParam("scopeId", scopeId.trim());
                            }
                            return builder.build(merchantId, roleCode);
                        })
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public RolePageOutboundResult listRoles(
            String merchantId, String name, int page, int size, String scopeKey, String scopeId
    ) {
        RolePageHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri(uriBuilder -> {
                            UriBuilder builder = uriBuilder.path("/internal/v1/merchants/{merchantId}/roles")
                                    .queryParam("page", page)
                                    .queryParam("size", size);
                            if (name != null && !name.isBlank()) {
                                builder.queryParam("name", name.trim());
                            }
                            if (scopeKey != null && !scopeKey.isBlank()) {
                                builder.queryParam("scopeKey", scopeKey.trim());
                            }
                            if (scopeId != null && !scopeId.isBlank()) {
                                builder.queryParam("scopeId", scopeId.trim());
                            }
                            return builder.build(merchantId);
                        })
                        .retrieve()
                        .bodyToMono(RolePageHttpResponse.class));
        if (response == null) {
            return new RolePageOutboundResult(Collections.emptyList(), page, size, 0L);
        }
        return mapper.toRolePageResult(response);
    }

    @Override
    public List<AuthorityOptionOutboundResult> listAssignableMerchantAuthorities(String merchantId) {
        ParameterizedTypeReference<List<AssignableAuthorityHttpResponse>> typeRef =
                new ParameterizedTypeReference<>() {};
        List<AssignableAuthorityHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/{merchantId}/roles/assignable-authorities", merchantId)
                        .retrieve()
                        .bodyToMono(typeRef));
        if (responses == null) {
            return Collections.emptyList();
        }
        return mapper.toAuthorityOptionList(responses);
    }

    @Override
    public MerchantOutboundResult approveMerchant(String merchantId, String actorId) {
        return transitionLifecycle(merchantId, "approve", actorId, null, null);
    }

    @Override
    public MerchantOutboundResult rejectMerchant(String merchantId, String actorId, String reason) {
        return transitionLifecycle(merchantId, "reject", actorId, reason, null);
    }

    @Override
    public MerchantOutboundResult requestChanges(String merchantId, String actorId, String comments) {
        return transitionLifecycle(merchantId, "request-changes", actorId, null, comments);
    }

    @Override
    public MerchantOutboundResult suspendMerchant(String merchantId, String actorId, String reason) {
        return transitionLifecycle(merchantId, "suspend", actorId, reason, null);
    }

    @Override
    public MerchantOutboundResult reactivateMerchant(String merchantId, String actorId) {
        return transitionLifecycle(merchantId, "reactivate", actorId, null, null);
    }

    @Override
    public MerchantOutboundResult closeMerchant(String merchantId, String actorId) {
        return transitionLifecycle(merchantId, "close", actorId, null, null);
    }

    private MerchantOutboundResult transitionLifecycle(
            String merchantId, String action, String actorId, String reason, String comments) {
        MerchantHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/merchants/{merchantId}/" + action)
                                    .queryParam("actorId", actorId);
                            if (reason != null) {
                                b.queryParam("reason", reason);
                            }
                            if (comments != null) {
                                b.queryParam("comments", comments);
                            }
                            return b.build(merchantId);
                        })
                        .retrieve()
                        .bodyToMono(MerchantHttpResponse.class));
        return mapper.toMerchantResult(response);
    }

    @Override
    public List<MerchantOutboundResult> listReviewQueue(String status) {
        List<MerchantHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/merchants/review-queue");
                            if (status != null) {
                                b.queryParam("status", status);
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<MerchantHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toMerchantResultList(responses);
    }

    @Override
    public C2CApplicationOutboundResult getC2CApplication(String applicantUserId) {
        Optional<C2CApplicationHttpResponse> response = executor.callOptional(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/applications/c2c/me")
                        .retrieve()
                        .bodyToMono(C2CApplicationHttpResponse.class));
        return response.map(mapper::toC2CResult).orElse(null);
    }

    @Override
    public BusinessMerchantApplicationOutboundResult getBusinessApplication(String applicantUserId) {
        Optional<BusinessMerchantApplicationHttpResponse> response = executor.callOptional(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/merchants/applications/business/me")
                        .retrieve()
                        .bodyToMono(BusinessMerchantApplicationHttpResponse.class));
        return response.map(mapper::toBusinessResult).orElse(null);
    }
}
