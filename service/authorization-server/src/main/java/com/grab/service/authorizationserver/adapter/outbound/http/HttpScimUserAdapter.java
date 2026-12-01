package com.grab.service.authorizationserver.adapter.outbound.http;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.authorizationserver.port.outbound.ScimClientPort;
import com.grab.service.contract.http.account.identity.UpdateScimStatusHttpRequest;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.grab.service.contract.http.account.scim.ScimUser;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Component
public class HttpScimUserAdapter implements ScimClientPort {

    private static final Logger LOG = Loggers.getLogger(HttpScimUserAdapter.class);

    private final WebClient accountWebClient;

    public HttpScimUserAdapter(@Qualifier("authorizationAccountWebClient") WebClient accountWebClient) {
        this.accountWebClient = accountWebClient;
    }

    @Override
    public ScimUser provisionUser(ScimUser request) {
        try {
            return accountWebClient.post()
                    .uri("/internal/v1/identity/scim/users")
                    .bodyValue(request)
                    .retrieve()
                    .bodyToMono(ScimUser.class)
                    .block();
        } catch (RuntimeException e) {
            LOG.warn("Failed to provision user over SCIM HTTP: {}", e.getMessage());
            throw new RuntimeException("SCIM provisioning failed", e);
        }
    }

    @Override
    public ScimUser getUser(String idOrExternalId) {
        try {
            return accountWebClient.get()
                    .uri("/internal/v1/identity/scim/users/by-identifier/{id}", idOrExternalId)
                    .retrieve()
                    .bodyToMono(ScimUser.class)
                    .block();
        } catch (WebClientResponseException.NotFound ignored) {
            return null;
        } catch (RuntimeException e) {
            LOG.warn("Failed to get user over SCIM HTTP: {}", e.getMessage());
            return null;
        }
    }

    @Override
    public ScimUser updateUserStatus(String idOrExternalId, boolean active) {
        try {
            return accountWebClient.patch()
                    .uri("/internal/v1/identity/scim/users/by-identifier/{id}/status", idOrExternalId)
                    .bodyValue(new UpdateScimStatusHttpRequest(active))
                    .retrieve()
                    .bodyToMono(ScimUser.class)
                    .block();
        } catch (RuntimeException e) {
            LOG.warn("Failed to update user status over SCIM HTTP: {}", e.getMessage());
            throw new RuntimeException("SCIM update status failed", e);
        }
    }

    @Override
    public ScimAccessContextExtension getUserAccessContexts(String idOrExternalId) {
        try {
            return accountWebClient.get()
                    .uri("/internal/v1/identity/scim/users/by-identifier/{id}/access-contexts", idOrExternalId)
                    .retrieve()
                    .bodyToMono(ScimAccessContextExtension.class)
                    .block();
        } catch (WebClientResponseException.NotFound ignored) {
            return null;
        } catch (RuntimeException e) {
            LOG.warn("Failed to get user access contexts over SCIM HTTP: {}", e.getMessage());
            return null;
        }
    }
}
