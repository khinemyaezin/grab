package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.web.http.CookieSerializer;
import org.springframework.session.web.http.DefaultCookieSerializer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.ResourceAccessException;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SellerOidcLoginFailureHandlerTest {

    private static final URI UI_URI = URI.create("http://localhost:3000/");

    private static SellerOidcProperties properties(URI ui) {
        return new SellerOidcProperties(
                "http://localhost:9000",
                "grab-seller-api",
                List.of("openid", "profile"),
                "seller-bff",
                "secret",
                "seller-bff",
                "secret",
                "http://localhost:8080/login/oauth2/code/seller",
                ui,
                ui,
                null, null, null, null, null, null, null, null, null,
                false,
                "GRAB_SELLER_SESSION",
                "grab:seller",
                Duration.ofDays(7),
                Duration.ofSeconds(2),
                Duration.ofSeconds(6),
                Duration.ofSeconds(5),
                Duration.ofSeconds(30),
                Duration.ofSeconds(5),
                Duration.ofMinutes(10),
                Duration.ofSeconds(60),
                50
        );
    }

    private static CookieSerializer cookieSerializer() {
        DefaultCookieSerializer serializer = new DefaultCookieSerializer();
        serializer.setCookieName("GRAB_SELLER_SESSION");
        serializer.setCookiePath("/");
        serializer.setUseSecureCookie(false);
        serializer.setUseHttpOnlyCookie(true);
        serializer.setSameSite("Lax");
        return serializer;
    }

    private static SellerOidcLoginFailureHandler handler(SimpleMeterRegistry metrics, URI ui) {
        return new SellerOidcLoginFailureHandler(metrics, properties(ui), cookieSerializer());
    }

    @Test
    void redirectsToFailedReasonClearsStaleCookieSetsSecurityHeadersAndIncrementsMetric() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        request.setParameter("code", "sensitive-code");
        request.setParameter("state", "sensitive-state");
        request.setCookies(new Cookie("GRAB_SELLER_SESSION", "stale-session-id"));
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error("invalid_token", "raw internal detail", null))
        );

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=failed");
        assertThat(response.getRedirectedUrl())
                .doesNotContain("sensitive-code")
                .doesNotContain("sensitive-state")
                .doesNotContain("raw internal detail");
        assertThat(response.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(response.getHeader(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        assertThat(response.getHeaders(HttpHeaders.SET_COOKIE)).hasSize(1);
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE))
                .contains("GRAB_SELLER_SESSION=")
                .contains("Max-Age=0")
                .contains("Path=/")
                .contains("HttpOnly")
                .contains("SameSite=Lax");
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void doesNotEmitSetCookieWhenSessionIsMissingAndClientSentNoCookie() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error("authorization_request_not_found"))
        );

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=expired");
        assertThat(response.getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void redirectsToExpiredReasonForMissingStateAndInvalidGrant() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);

        for (String errorCode : List.of(
                "authorization_request_not_found",
                "invalid_state_parameter",
                OAuth2ErrorCodes.INVALID_GRANT
        )) {
            MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
            MockHttpServletResponse response = new MockHttpServletResponse();

            handler.onAuthenticationFailure(
                    request,
                    response,
                    new OAuth2AuthenticationException(new OAuth2Error(errorCode))
            );

            assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
            assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=expired");
        }

        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(3.0);
    }

    @Test
    void redirectsToDeniedReasonForAccessDenied() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error(OAuth2ErrorCodes.ACCESS_DENIED))
        );

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=denied");
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void redirectsToUnavailableReasonWhenUpstreamResourceAccessFails() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        BadCredentialsException exception = new BadCredentialsException(
                "upstream timeout",
                new ResourceAccessException("Connection refused")
        );

        handler.onAuthenticationFailure(request, response, exception);

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=unavailable");
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void redirectsToUnavailableReasonWhenUpstreamReturns5xx() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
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

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=unavailable");
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void redirectsToUiWithoutClearingSessionAndSetsSecurityHeadersWhenAuthenticatedSessionExists() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
        MockHttpSession session = new MockHttpSession();
        SecurityContext context = new SecurityContextImpl(
                UsernamePasswordAuthenticationToken.authenticated("user-1", "", List.of())
        );
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error("authorization_request_not_found"))
        );

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/");
        assertThat(response.getHeader("Referrer-Policy")).isEqualTo("no-referrer");
        assertThat(response.getHeader(HttpHeaders.CACHE_CONTROL)).isEqualTo("no-store");
        assertThat(session.isInvalid()).isFalse();
        assertThat(response.getHeader(HttpHeaders.SET_COOKIE)).isNull();
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void invalidatesSessionWithoutDuplicateCookieWriteWhenSessionOnlyHasAnonymousAuthentication() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
        MockHttpSession session = new MockHttpSession();
        SecurityContext context = new SecurityContextImpl(
                new AnonymousAuthenticationToken("key", "anonymousUser", List.of(new SimpleGrantedAuthority("ROLE_ANONYMOUS")))
        );
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error("authorization_request_not_found"))
        );

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=expired");
        assertThat(session.isInvalid()).isTrue();
        // Spring Session's SessionRepositoryFilter emits the expiring cookie on invalidate().
        assertThat(response.getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void preservesSessionWhenAnotherTabHasPendingAuthorizationRequest() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, UI_URI);
        MockHttpSession session = new MockHttpSession();
        OAuth2AuthorizationRequest otherTabRequest = OAuth2AuthorizationRequest.authorizationCode()
                .clientId("seller-bff")
                .authorizationUri("http://localhost:9000/oauth2/authorize")
                .redirectUri("http://localhost:8080/login/oauth2/code/seller")
                .state("other-tab-state")
                .build();
        session.setAttribute(
                StateKeyedHttpSessionAuthorizationRequestRepository.SESSION_ATTR_AUTHORIZATION_REQUESTS,
                Map.of("other-tab-state", otherTabRequest)
        );

        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        request.setSession(session);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error("authorization_request_not_found"))
        );

        assertThat(response.getStatus()).isEqualTo(HttpServletResponse.SC_FOUND);
        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/login/error?reason=expired");
        assertThat(session.isInvalid()).isFalse();
        assertThat(response.getHeaders(HttpHeaders.SET_COOKIE)).isEmpty();
        assertThat(metrics.counter(SellerOidcLoginFailureHandler.CALLBACK_FAILED_METRIC).count()).isEqualTo(1.0);
    }

    @Test
    void stripsExistingQueryAndFragmentFromUiWhenBuildingLoginErrorUrl() throws Exception {
        SimpleMeterRegistry metrics = new SimpleMeterRegistry();
        SellerOidcLoginFailureHandler handler = handler(metrics, URI.create("http://localhost:3000/seller/?foo=bar#hash"));
        MockHttpServletRequest request = new MockHttpServletRequest("GET", SellerOidcRoutes.CALLBACK);
        MockHttpServletResponse response = new MockHttpServletResponse();

        handler.onAuthenticationFailure(
                request,
                response,
                new OAuth2AuthenticationException(new OAuth2Error("authorization_request_not_found"))
        );

        assertThat(response.getRedirectedUrl()).isEqualTo("http://localhost:3000/seller/login/error?reason=expired");
    }
}
