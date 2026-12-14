package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.grab.service.sellerbff.internal.adapter.outbound.http.mapper.IdentityAdminHttpClientMapper;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessContextOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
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
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SellerIdentityAdminHttpClientAdapterTest {

    @Test
    void findCurrentUserCallsUsersMeEndpointAndMapsResponse() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        String body = """
                {
                  "id": "plat-1",
                  "email": "seller@grab.test",
                  "status": "ACTIVE",
                  "createdAt": "2026-12-13T00:00:00Z",
                  "accessContexts": []
                }
                """;
        ExchangeFunction exchangeFunction = request -> {
            captured.set(request);
            ClientResponse response = ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(body)
                    .build();
            return Mono.just(response);
        };
        WebClient webClient = WebClient.builder()
                .baseUrl("http://account-service:8081")
                .exchangeFunction(exchangeFunction)
                .build();
        WebClientExecutor executor = new WebClientExecutor();
        IdentityAdminHttpClientMapper mapper = mock(IdentityAdminHttpClientMapper.class);
        UserDetailHttpResponse httpResponse = new UserDetailHttpResponse(
                "plat-1",
                "seller@grab.test",
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of()
        );
        UserProfileDetailOutboundResult mapped = new UserProfileDetailOutboundResult(
                "plat-1",
                "seller@grab.test",
                "ACTIVE",
                "2026-12-13T00:00:00Z",
                List.of()
        );
        when(mapper.toUserDetailResult(httpResponse)).thenReturn(mapped);

        SellerIdentityAdminHttpClientAdapter adapter = new SellerIdentityAdminHttpClientAdapter(
                webClient,
                executor,
                mapper
        );

        Optional<UserProfileDetailOutboundResult> actual = adapter.findCurrentUser();

        assertThat(actual).contains(mapped);
        ClientRequest sentRequest = captured.get();
        assertThat(sentRequest).isNotNull();
        HttpMethod method = sentRequest.method();
        URI url = sentRequest.url();
        assertThat(method).isEqualTo(HttpMethod.GET);
        assertThat(url.getPath()).isEqualTo("/internal/v1/identity/users/me");
    }

    @Test
    void findCurrentUserReturnsEmptyOnNotFound() {
        ExchangeFunction exchangeFunction = request -> {
            ClientResponse response = ClientResponse.create(HttpStatus.NOT_FOUND).build();
            return Mono.just(response);
        };
        WebClient webClient = WebClient.builder()
                .baseUrl("http://account-service:8081")
                .exchangeFunction(exchangeFunction)
                .build();
        WebClientExecutor executor = new WebClientExecutor();
        IdentityAdminHttpClientMapper mapper = mock(IdentityAdminHttpClientMapper.class);
        SellerIdentityAdminHttpClientAdapter adapter = new SellerIdentityAdminHttpClientAdapter(
                webClient,
                executor,
                mapper
        );

        Optional<UserProfileDetailOutboundResult> actual = adapter.findCurrentUser();

        assertThat(actual).isEmpty();
    }

    @Test
    void listCurrentUserContextsCallsAccessMeContextsEndpoint() {
        AtomicReference<ClientRequest> captured = new AtomicReference<>();
        String body = """
                [
                  {
                    "assignmentId": "assign-1",
                    "roleCodes": ["MERCHANT_OWNER"],
                    "scopeKey": "merchant.account",
                    "scopeId": "mer-1",
                    "expiresAt": null,
                    "title": "Merchant 1",
                    "subtitle": "Owner"
                  }
                ]
                """;
        ExchangeFunction exchangeFunction = request -> {
            captured.set(request);
            ClientResponse response = ClientResponse.create(HttpStatus.OK)
                    .header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                    .body(body)
                    .build();
            return Mono.just(response);
        };
        WebClient webClient = WebClient.builder()
                .baseUrl("http://account-service:8081")
                .exchangeFunction(exchangeFunction)
                .build();
        WebClientExecutor executor = new WebClientExecutor();
        IdentityAdminHttpClientMapper mapper = mock(IdentityAdminHttpClientMapper.class);
        List<AccessContextHttpResponse> httpResponses = List.of(
                new AccessContextHttpResponse(
                        "assign-1", Set.of("MERCHANT_OWNER"), "merchant.account", "mer-1", null, "Merchant 1", "Owner"
                )
        );
        List<AccessContextOutboundResult> mapped = List.of(
                new AccessContextOutboundResult(
                        "assign-1", Set.of("MERCHANT_OWNER"), "merchant.account", "mer-1", null, "Merchant 1", "Owner"
                )
        );
        when(mapper.toContextResultList(httpResponses)).thenReturn(mapped);

        SellerIdentityAdminHttpClientAdapter adapter = new SellerIdentityAdminHttpClientAdapter(
                webClient,
                executor,
                mapper
        );

        List<AccessContextOutboundResult> actual = adapter.listCurrentUserContexts();

        assertThat(actual).isEqualTo(mapped);
        ClientRequest sentRequest = captured.get();
        assertThat(sentRequest).isNotNull();
        HttpMethod method = sentRequest.method();
        URI url = sentRequest.url();
        assertThat(method).isEqualTo(HttpMethod.GET);
        assertThat(url.getPath()).isEqualTo("/internal/v1/identity/access/me/contexts");
    }
}
