package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.identity.AuthTokensHttpResponse;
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
