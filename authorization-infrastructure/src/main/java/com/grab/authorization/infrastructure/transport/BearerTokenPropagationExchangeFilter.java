package com.grab.authorization.infrastructure.transport;

import com.grab.authorization.infrastructure.security.ActorAuthenticationToken;
import org.springframework.http.HttpHeaders;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ExchangeFilterFunction;

import java.util.Optional;

public final class BearerTokenPropagationExchangeFilter {

    private BearerTokenPropagationExchangeFilter() {
    }

    public static ExchangeFilterFunction propagateBearerToken() {
        return (request, next) -> {
            HttpHeaders requestHeaders = request.headers();
            if (requestHeaders.containsKey(HttpHeaders.AUTHORIZATION)) {
                return next.exchange(request);
            }
            Optional<String> token = currentBearerToken();
            if (token.isEmpty()) {
                return next.exchange(request);
            }
            String bearerToken = token.get();
            ClientRequest authorized = ClientRequest.from(request)
                    .headers(headers -> headers.setBearerAuth(bearerToken))
                    .build();
            return next.exchange(authorized);
        };
    }

    private static Optional<String> currentBearerToken() {
        SecurityContext context = SecurityContextHolder.getContext();
        if (context == null) {
            return Optional.empty();
        }
        Authentication authentication = context.getAuthentication();
        if (authentication instanceof ActorAuthenticationToken actorToken) {
            return actorToken.bearerToken();
        }
        return Optional.empty();
    }
}
