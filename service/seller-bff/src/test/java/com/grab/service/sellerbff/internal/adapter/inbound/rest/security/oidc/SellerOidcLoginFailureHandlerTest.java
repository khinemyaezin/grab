package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

class SellerOidcLoginFailureHandlerTest {

    @Test
    void returnsUnauthorizedAndIncrementsMetricForOAuth2Rejection() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = new SellerOidcLoginFailureHandler(metrics);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error("invalid_token"))
        );

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_UNAUTHORIZED);
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void returnsServiceUnavailableWhenUpstreamResourceAccessFails() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = new SellerOidcLoginFailureHandler(metrics);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        BadCredentialsException exception = new BadCredentialsException(
                "upstream timeout",
                new ResourceAccessException("Connection refused")
        );

        handler.onAuthenticationFailure(request, response, exception);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void returnsServiceUnavailableWhenUpstreamReturns5xx() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = new SellerOidcLoginFailureHandler(metrics);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        HttpServerErrorException upstreamError = HttpServerErrorException.create(
                HttpStatus.BAD_GATEWAY,
                "Bad Gateway",
                HttpHeaders.EMPTY,
                new byte[0],
                StandardCharsets.UTF_8
        );
        OAuth2AuthenticationException exception = new OAuth2AuthenticationException(
                new OAuth2Error("server_error"),
                upstreamError
        );

        handler.onAuthenticationFailure(request, response, exception);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }
}
