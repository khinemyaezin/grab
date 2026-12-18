package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.identity.AssignAccessHttpRequest;
import com.grab.service.contract.http.account.identity.AssignableAuthorityHttpResponse;
import com.grab.service.contract.http.account.identity.AuthTokensHttpResponse;
import com.grab.service.contract.http.account.identity.ChangeAssignmentStatusHttpRequest;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.grab.service.contract.http.account.identity.RoleSuggestionHttpResponse;
import com.grab.service.contract.http.account.identity.SwitchContextHttpRequest;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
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
    public Optional<UserProfileDetailOutboundResult> findCurrentUser() {
        Optional<UserDetailHttpResponse> response = executor.callOptional(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/identity/users/me")
                        .retrieve()
                        .bodyToMono(UserDetailHttpResponse.class));
        return response.map(mapper::toUserDetailResult);
    }

    @Override
    public RoleOutboundResult createRole(CreateRoleRecord request) {
        RoleItemHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/identity/roles")
                        .bodyValue(mapper.toCreateRoleRequest(request))
                        .retrieve()
                        .bodyToMono(RoleItemHttpResponse.class));
        return mapper.toRoleResult(response);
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
    public RolePageOutboundResult listRoles(String name, int page, int size) {
        RolePageHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri(uriBuilder -> {
                            var b = uriBuilder.path("/internal/v1/identity/roles")
                                    .queryParam("page", page)
                                    .queryParam("size", size);
                            if (name != null && !name.isBlank()) {
                                b.queryParam("name", name.trim());
                            }
                            return b.build();
                        })
                        .retrieve()
                        .bodyToMono(RolePageHttpResponse.class));
        if (response == null) {
            return new RolePageOutboundResult(Collections.emptyList(), page, size, 0L);
        }
        return mapper.toRolePageResult(response);
    }

    @Override
    public List<RoleSearchOutboundResult> searchRoles(String name) {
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
    public List<AuthorityOptionOutboundResult> listAssignableMerchantAuthorities() {
        List<AssignableAuthorityHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/identity/roles/assignable-authorities")
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<AssignableAuthorityHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toAuthorityOptionList(responses);
    }

    @Override
    public AccessAssignmentOutboundResult grantAccess(
            GrantAccessRecord request,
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
        return mapper.toAssignmentResult(response);
    }

    @Override
    public AccessAssignmentOutboundResult changeAssignmentStatus(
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
        return mapper.toAssignmentResult(response);
    }

    @Override
    public List<AccessAssignmentOutboundResult> listAssignmentsForUser(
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
        return responses == null ? Collections.emptyList() : mapper.toAssignmentResultList(responses);
    }

    @Override
    public List<AccessContextOutboundResult> listCurrentUserContexts() {
        List<AccessContextHttpResponse> responses = executor.call(SERVICE_NAME, () ->
                accountWebClient.get()
                        .uri("/internal/v1/identity/access/me/contexts")
                        .retrieve()
                        .bodyToMono(new ParameterizedTypeReference<List<AccessContextHttpResponse>>() {}));
        return responses == null ? Collections.emptyList() : mapper.toContextResultList(responses);
    }

    @Override
    public SellerAuthOutboundResult switchAccessContext(
            String userId, String targetAssignmentId, String currentRefreshToken) {
        SwitchContextHttpRequest body = new SwitchContextHttpRequest(userId, targetAssignmentId, currentRefreshToken);
        AuthTokensHttpResponse response = executor.call(SERVICE_NAME, () ->
                accountWebClient.post()
                        .uri("/internal/v1/identity/access/switch-context")
                        .bodyValue(body)
                        .retrieve()
                        .bodyToMono(AuthTokensHttpResponse.class));
        return mapper.toAuthResult(response);
    }
}
