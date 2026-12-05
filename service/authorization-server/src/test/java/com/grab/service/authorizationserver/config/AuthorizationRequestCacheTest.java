package com.grab.service.authorizationserver.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.security.web.savedrequest.SavedRequest;
import org.springframework.security.web.util.matcher.RequestMatcher;

import static org.assertj.core.api.Assertions.assertThat;

class AuthorizationRequestCacheTest {

    private final AuthorizationIssuerSecurityConfig config = new AuthorizationIssuerSecurityConfig();
    private final RequestCache requestCache = config.authorizationRequestCache();

    @Test
    void savesAuthorizeHtmlNavigationAndPreservesItAgainstBackgroundProbes() {
        MockHttpSession session = new MockHttpSession();

        MockHttpServletRequest authorizeRequest = browserGet(
                session,
                "/oauth2/authorize",
                "response_type=code&client_id=seller-bff&state=state-1",
                "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8",
                "navigate"
        );
        requestCache.saveRequest(authorizeRequest, new MockHttpServletResponse());

        MockHttpServletRequest backgroundProbe = browserGet(
                session,
                "/.well-known/appspecific/com.chrome.devtools.json",
                null,
                "*/*",
                "no-cors"
        );
        requestCache.saveRequest(backgroundProbe, new MockHttpServletResponse());

        MockHttpServletRequest arbitraryPage = browserGet(
                session,
                "/apple-touch-icon.png",
                null,
                "text/html",
                "navigate"
        );
        requestCache.saveRequest(arbitraryPage, new MockHttpServletResponse());

        SavedRequest saved = requestCache.getRequest(authorizeRequest, new MockHttpServletResponse());
        assertThat(saved).isNotNull();
        assertThat(saved.getRedirectUrl())
                .isEqualTo("http://localhost/oauth2/authorize?response_type=code&client_id=seller-bff&state=state-1&continue");
    }

    @Test
    void ignoresNonNavigationAuthorizeRequestsAndPostRequests() {
        MockHttpSession session = new MockHttpSession();

        MockHttpServletRequest corsAuthorize = browserGet(
                session,
                "/oauth2/authorize",
                "client_id=seller-bff",
                "text/html",
                "cors"
        );
        requestCache.saveRequest(corsAuthorize, new MockHttpServletResponse());

        MockHttpServletRequest jsonAuthorize = browserGet(
                session,
                "/oauth2/authorize",
                "client_id=seller-bff",
                "application/json",
                null
        );
        requestCache.saveRequest(jsonAuthorize, new MockHttpServletResponse());

        MockHttpServletRequest postAuthorize = new MockHttpServletRequest("POST", "/oauth2/authorize");
        postAuthorize.setServletPath("/oauth2/authorize");
        postAuthorize.setSession(session);
        postAuthorize.addHeader("Accept", "text/html");
        requestCache.saveRequest(postAuthorize, new MockHttpServletResponse());

        assertThat(requestCache.getRequest(corsAuthorize, new MockHttpServletResponse())).isNull();
    }

    @Test
    void htmlNavigationMatcherRejectsWildcardAndNonNavigateFetchModes() {
        RequestMatcher matcher = AuthorizationIssuerSecurityConfig.htmlNavigationMatcher();

        MockHttpServletRequest htmlNavigate = browserGet(null, "/anything", null, "text/html,*/*;q=0.8", "navigate");
        MockHttpServletRequest htmlNoHeader = browserGet(null, "/anything", null, "text/html", null);
        MockHttpServletRequest wildcardOnly = browserGet(null, "/anything", null, "*/*", null);
        MockHttpServletRequest corsFetch = browserGet(null, "/anything", null, "text/html", "cors");

        assertThat(matcher.matches(htmlNavigate)).isTrue();
        assertThat(matcher.matches(htmlNoHeader)).isTrue();
        assertThat(matcher.matches(wildcardOnly)).isFalse();
        assertThat(matcher.matches(corsFetch)).isFalse();
    }

    private static MockHttpServletRequest browserGet(
            MockHttpSession session,
            String path,
            String queryString,
            String accept,
            String fetchMode
    ) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);
        request.setServletPath(path);
        if (queryString != null) {
            request.setQueryString(queryString);
        }
        if (session != null) {
            request.setSession(session);
        }
        if (accept != null) {
            request.addHeader("Accept", accept);
        }
        if (fetchMode != null) {
            request.addHeader("Sec-Fetch-Mode", fetchMode);
        }
        return request;
    }
}
