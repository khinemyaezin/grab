package com.grab.authorization.infrastructure.transport;

import com.grab.authorization.infrastructure.security.ActorAuthenticationToken;
import com.grab.framework.security.AuthenticatedActor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

class BearerTokenPropagationExchangeFilterTest {

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void attachesBearerTokenFromActorAuthenticationToken() {
        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of(),
                Set.of()
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new ActorAuthenticationToken(actor, "jwt-abc-123"));
        SecurityContextHolder.setContext(context);

        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        WebClient client = WebClient.builder()
                .baseUrl("http://merchandising-service:8082")
                .filter(BearerTokenPropagationExchangeFilter.propagateBearerToken())
                .exchangeFunction(request -> {
                    captured.set(request);
                    return Mono.just(ClientResponse.create(HttpStatus.OK).build());
                })
                .build();

        client.get().uri("/internal/v1/inventory/facilities/locations").retrieve().toBodilessEntity().block();

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().headers().getFirst(HttpHeaders.AUTHORIZATION)).isEqualTo("Bearer jwt-abc-123");
    }

    @Test
    void omitsAuthorizationHeaderWhenUnauthenticatedOrTokenAbsent() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        WebClient client = WebClient.builder()
                .baseUrl("http://merchandising-service:8082")
                .filter(BearerTokenPropagationExchangeFilter.propagateBearerToken())
                .exchangeFunction(request -> {
                    captured.set(request);
                    return Mono.just(ClientResponse.create(HttpStatus.OK).build());
                })
                .build();

        client.get().uri("/internal/v1/inventory/facilities/locations").retrieve().toBodilessEntity().block();

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().headers().containsKey(HttpHeaders.AUTHORIZATION)).isFalse();
    }

    @Test
    void preservesExistingAuthorizationHeaderWithoutOverwriting() {
        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of(),
                Set.of()
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new ActorAuthenticationToken(actor, "actor-jwt-token"));
        SecurityContextHolder.setContext(context);

        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        WebClient client = WebClient.builder()
                .baseUrl("http://merchandising-service:8082")
                .filter(BearerTokenPropagationExchangeFilter.propagateBearerToken())
                .exchangeFunction(request -> {
                    captured.set(request);
                    return Mono.just(ClientResponse.create(HttpStatus.OK).build());
                })
                .build();

        client.get()
                .uri("/internal/v1/inventory/facilities/locations")
                .header(HttpHeaders.AUTHORIZATION, "Bearer explicit-override-token")
                .retrieve()
                .toBodilessEntity()
                .block();

        assertThat(captured.get()).isNotNull();
        assertThat(captured.get().headers().getFirst(HttpHeaders.AUTHORIZATION))
                .isEqualTo("Bearer explicit-override-token");
    }
}
