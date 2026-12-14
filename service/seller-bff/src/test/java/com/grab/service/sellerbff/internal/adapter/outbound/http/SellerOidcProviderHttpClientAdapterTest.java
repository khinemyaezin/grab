package com.grab.service.sellerbff.internal.adapter.outbound.http;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.ExchangeFunction;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.net.URI;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SellerOidcProviderHttpClientAdapterTest {

    @Test
    void revokesTokensViaOutboundHttpAndBuildsRegisterAndLogoutUrls() {
        List<ClientRequest> capturedRequests = new ArrayList<>();
        ExchangeFunction exchangeFunction = request -> {
            capturedRequests.add(request);
            return Mono.just(ClientResponse.create(HttpStatus.OK).build());
        };
        SellerOidcProviderProperties properties = new SellerOidcProviderProperties(
                "http://localhost:9000",
                "seller",
                "secret",
                URI.create("http://localhost:5173/"),
                null,
                null,
                Duration.ofSeconds(2),
                Duration.ofSeconds(6)
        );
        SellerOidcProviderHttpClientAdapter adapter = new SellerOidcProviderHttpClientAdapter(
                properties,
                WebClient.builder().exchangeFunction(exchangeFunction)
        );

        assertThat(adapter.registerUri()).isEqualTo(URI.create("http://localhost:9000/register"));
        assertThat(adapter.logoutDestination("id-token-1", "http://localhost:9000/connect/logout"))
                .isEqualTo(URI.create(
                        "http://localhost:9000/connect/logout?id_token_hint=id-token-1&post_logout_redirect_uri=http://localhost:5173/"
                ));

        adapter.revokeTokens("http://localhost:9000/oauth2/revoke", "refresh-1", "access-1");

        assertThat(capturedRequests).hasSize(2);
        for (ClientRequest request : capturedRequests) {
            assertThat(request.method()).isEqualTo(HttpMethod.POST);
            assertThat(request.url()).isEqualTo(URI.create("http://localhost:9000/oauth2/revoke"));
            assertThat(request.headers().getFirst(HttpHeaders.AUTHORIZATION)).startsWith("Basic ");
        }
    }
}
