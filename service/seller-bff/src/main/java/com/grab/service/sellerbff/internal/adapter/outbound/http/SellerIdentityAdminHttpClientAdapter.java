package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.identity.AssignAccessHttpRequest;
import com.grab.service.contract.http.account.identity.AuthTokensHttpResponse;
import com.grab.service.contract.http.account.identity.ChangeAssignmentStatusHttpRequest;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RoleSuggestionHttpResponse;
import com.grab.service.contract.http.account.identity.SwitchContextHttpRequest;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.grab.service.contract.http.account.identity.UserSummaryHttpResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.GrantAccessRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessAssignmentResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleSearchResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UserProfileDetailResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.IdentityAdminHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class SellerIdentityAdminHttpClientAdapter implements SellerIdentityAdminOutboundPort {

    private static final String SERVICE_NAME = "account-service";

    private final WebClient accountWebClient;
    private final WebClientExecutor executor;
    private final IdentityAdminHttpClientMapper mapper;

    public SellerIdentityAdminHttpClientAdapter(
            @Qualifier("accountWebClient") WebClient accountWebClient,
            WebClientExecutor executor,
            IdentityAdminHttpClientMapper mapper) {
        this.accountWebClient = accountWebClient;
        this.executor = executor;
        this.mapper = mapper;
    }

    @Override
    public Optional<UserProfileDetailResponse> findUserById(String userId) {
        if (userId == null || userId.isBlank()) {
            return Optional.empty();
        }
        return executor.callOptional(SERVICE_NAME, () ->
                        accountWebClient.get()
                                .uri("/internal/v1/identity/users/{userId}", userId)
                                .retrieve()
                                .bodyToMono(UserDetailHttpResponse.class))
                .map(mapper::toUserDetailResponse);
    }

    @Override
    public List<SellerUserProfileResponse> listUsers(int page, int size) {
        List<UserSummaryHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/identity/users")
                                .queryParam("page", page)
                                .queryParam("size", size)
                                .build())
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<UserSummaryHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toUserSummaryList(responses);
    }

    @Override
    public void changeUserStatus(String userId, String status) {
        executor.run(SERVICE_NAME, () ->
                accountWebClient.put()
                        .uri(uriBuilder -> uriBuilder
                                .path("/internal/v1/identity/users/{userId}/status")
                                .queryParam("status", status)
                                .build(userId))
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public RoleResponse createRole(CreateRoleRequest request) {
        RoleItemHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/identity/roles")
                        .bodyValue(mapper.toCreateRoleRequest(request))
                        .retrieve()
                        .bodyToMono(RoleItemHttpResponse.class));
        return mapper.toRoleResponse(response);
    }

    @Override
    public void grantAuthorityToRole(String roleCode, String authorityCode) {
        executor.run(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/identity/roles/{roleCode}/authorities/{authorityCode}",
                                roleCode, authorityCode)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public void revokeAuthorityFromRole(String roleCode, String authorityCode) {
        executor.run(SERVICE_NAME, () ->
                accountWebClient.delete()
                        .uri("/internal/v1/identity/roles/{roleCode}/authorities/{authorityCode}",
                                roleCode, authorityCode)
                        .retrieve()
                        .bodyToMono(Void.class));
    }

    @Override
    public List<RoleResponse> listRoles(String name, int page, int size) {
        List<RoleItemHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/identity/roles")
                                    .queryParam("page", page)
                                    .queryParam("size", size);
                            if (name != null) {
                                b.queryParam("name", name);
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<RoleItemHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toRoleResponseList(responses);
    }

    @Override
    public List<RoleSearchResponse> searchRoles(String name) {
        List<RoleSuggestionHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/identity/roles/search");
                            if (name != null) {
                                b.queryParam("name", name);
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<RoleSuggestionHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toRoleSearchList(responses);
    }

    @Override
    public AccessAssignmentResponse grantAccess(
            GrantAccessRequest request,
            String actorUserId,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoles) {
        AssignAccessHttpRequest body = new AssignAccessHttpRequest(
                request.userId(),
                request.roleCode(),
                request.scopeKey(),
                request.scopeId(),
                request.expiresAt(),
                actorUserId,
                actorScopeKey,
                actorScopeId,
                actorRoles
        );
        AccessAssignmentHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/identity/access/assignments")
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(AccessAssignmentHttpResponse.class));
        return mapper.toAssignmentResponse(response);
    }

    @Override
    public AccessAssignmentResponse changeAssignmentStatus(
            String assignmentId,
            String status,
            String actorUserId,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoles) {
        ChangeAssignmentStatusHttpRequest body = new ChangeAssignmentStatusHttpRequest(
                assignmentId,
                status,
                actorScopeKey,
                actorScopeId,
                actorUserId,
                actorRoles
        );
        AccessAssignmentHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.put()
                        .uri("/internal/v1/identity/access/assignments/{assignmentId}/status", assignmentId)
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(AccessAssignmentHttpResponse.class));
        return mapper.toAssignmentResponse(response);
    }

    @Override
    public List<AccessAssignmentResponse> listAssignmentsForUser(
            String userId, String actorScopeKey, String actorScopeId) {
        List<AccessAssignmentHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/identity/access/users/{userId}/assignments");
                            if (actorScopeKey != null) {
                                b.queryParam("actorScopeKey", actorScopeKey);
                            }
                            if (actorScopeId != null) {
                                b.queryParam("actorScopeId", actorScopeId);
                            }
                            return b.build(userId);
                        })
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<AccessAssignmentHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toAssignmentResponseList(responses);
    }

    @Override
    public List<AccessContextResponse> listAvailableContexts(String userId) {
        List<AccessContextHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/identity/access/users/{userId}/contexts", userId)
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<AccessContextHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toContextResponseList(responses);
    }

    @Override
    public SellerAuthResponse switchAccessContext(
            String userId, String targetAssignmentId, String currentRefreshToken) {
        SwitchContextHttpRequest body = new SwitchContextHttpRequest(userId, targetAssignmentId, currentRefreshToken);
        AuthTokensHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/identity/access/switch-context")
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(AuthTokensHttpResponse.class));
        return mapper.toAuthResponse(response);
    }
}
