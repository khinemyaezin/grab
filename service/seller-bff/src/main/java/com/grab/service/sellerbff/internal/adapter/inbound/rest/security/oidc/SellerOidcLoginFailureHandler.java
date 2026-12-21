package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.util.Objects;

@Component
final class SellerOidcLoginFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = Loggers.getLogger(SellerOidcLoginFailureHandler.class);
    static final String CALLBACK_FAILED_METRIC = "seller.oidc.callback.failed";
    static final String REASON_EXPIRED = "expired";
    static final String REASON_DENIED = "denied";
    static final String REASON_UNAVAILABLE = "unavailable";
    static final String REASON_FAILED = "failed";

    private final MeterRegistry metrics;
    private final SellerOidcProperties properties;

    SellerOidcLoginFailureHandler(MeterRegistry metrics, SellerOidcProperties properties) {
        this.metrics = Objects.requireNonNull(metrics, "metrics is required");
        this.properties = Objects.requireNonNull(properties, "properties is required");
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        String code = exception instanceof OAuth2AuthenticationException oauth
                ? oauth.getError().getErrorCode()
                : exception.getClass().getSimpleName();
        Throwable cause = exception.getCause();
        boolean unavailable = cause instanceof ResourceAccessException
                || (cause instanceof RestClientResponseException httpError
                && httpError.getStatusCode().is5xxServerError());
        String reason = resolveReason(code, unavailable);
        metrics.counter(CALLBACK_FAILED_METRIC).increment();
        log.warn("Seller OIDC callback rejected code={} unavailable={} reason={}", code, unavailable, reason);
        if (hasAuthenticatedSession(request)) {
            response.sendRedirect(properties.ui().toASCIIString());
            return;
        }
        response.sendRedirect(properties.loginErrorUrl(reason));
    }

    private static String resolveReason(String code, boolean unavailable) {
        if (unavailable) {
            return REASON_UNAVAILABLE;
        }
        if ("authorization_request_not_found".equals(code)
                || "invalid_state_parameter".equals(code)
                || OAuth2ErrorCodes.INVALID_GRANT.equals(code)) {
            return REASON_EXPIRED;
        }
        if (OAuth2ErrorCodes.ACCESS_DENIED.equals(code)) {
            return REASON_DENIED;
        }
        return REASON_FAILED;
    }

    private static boolean hasAuthenticatedSession(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            return false;
        }
        Object attribute = session.getAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY);
        if (!(attribute instanceof SecurityContext context)) {
            return false;
        }
        Authentication authentication = context.getAuthentication();
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
