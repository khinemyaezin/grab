package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.util.Objects;

@Component
final class SellerOidcLoginFailureHandler implements AuthenticationFailureHandler {

    private static final Logger log = Loggers.getLogger(SellerOidcLoginFailureHandler.class);
    static final String CALLBACK_FAILED_METRIC = "seller.oidc.callback.failed";

    private final MeterRegistry metrics;

    SellerOidcLoginFailureHandler(MeterRegistry metrics) {
        this.metrics = Objects.requireNonNull(metrics, "metrics is required");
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
        metrics.counter(CALLBACK_FAILED_METRIC).increment();
        log.warn("Seller OIDC callback rejected code={} unavailable={}", code, unavailable);
        int status = unavailable
                ? HttpServletResponse.SC_SERVICE_UNAVAILABLE
                : HttpServletResponse.SC_UNAUTHORIZED;
        response.sendError(status);
    }
}
