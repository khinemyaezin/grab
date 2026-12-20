package com.grab.service.authorizationserver.adapter.outbound.http;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.authorizationserver.port.outbound.AccountIdentityPort;
import com.grab.service.contract.http.account.identity.AccountSubjectHttpResponse;
import com.grab.service.contract.http.account.identity.VerifyAccountCredentialsHttpRequest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;

@Component
public class HttpAccountIdentityAdapter implements AccountIdentityPort {

    private static final Logger LOG = Loggers.getLogger(HttpAccountIdentityAdapter.class);

    private final WebClient accountWebClient;

    public HttpAccountIdentityAdapter(@Qualifier("authorizationAccountWebClient") WebClient accountWebClient) {
        this.accountWebClient = accountWebClient;
    }

    @Override
    public Subject verify(String email, String password) {
        try {
            AccountSubjectHttpResponse response = accountWebClient.post()
                    .uri("/internal/v1/identity/account-auth/verify")
                    .bodyValue(new VerifyAccountCredentialsHttpRequest(email, password))
                    .retrieve()
                    .bodyToMono(AccountSubjectHttpResponse.class)
                    .block();
            return toSubject(response);
        } catch (WebClientResponseException.NotFound ignored) {
            return null;
        } catch (RuntimeException exception) {
            throw unavailable(exception);
        }
    }

    @Override
    public Subject resolve(String userId) {
        try {
            AccountSubjectHttpResponse response = accountWebClient.get()
                    .uri("/internal/v1/identity/account-auth/subjects/{userId}", userId)
                    .retrieve()
                    .bodyToMono(AccountSubjectHttpResponse.class)
                    .block();
            return toSubject(response);
        } catch (WebClientResponseException.NotFound ignored) {
            return null;
        } catch (RuntimeException exception) {
            throw unavailable(exception);
        }
    }

    private static Subject toSubject(AccountSubjectHttpResponse response) {
        return response == null ? null : new Subject(response.userId(), response.authenticationVersion());
    }

    private AccountUnavailableException unavailable(Exception exception) {
        Throwable cause = exception;
        while (cause.getCause() != null && cause.getCause() != cause) {
            cause = cause.getCause();
        }
        String failure = cause.getClass().getSimpleName();
        LOG.warn("Account authentication HTTP call failed cause={}", failure);
        return new AccountUnavailableException("Account authentication is unavailable", exception);
    }
}
