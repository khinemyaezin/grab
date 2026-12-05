package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestCustomizers;
import org.springframework.security.oauth2.core.endpoint.OAuth2AuthorizationRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Optional;
import java.util.function.Consumer;

@Component
public class SellerAuthorizationRequestCustomizer implements Consumer<OAuth2AuthorizationRequest.Builder> {
    private static final String PARAM_PROMPT = "prompt";

    private final PendingContextSwitchStore pendingContextSwitchStore;

    public SellerAuthorizationRequestCustomizer(PendingContextSwitchStore pendingContextSwitchStore) {
        this.pendingContextSwitchStore = pendingContextSwitchStore;
    }

    @Override
    public void accept(OAuth2AuthorizationRequest.Builder builder) {
        Consumer<OAuth2AuthorizationRequest.Builder> pkceCustomizer = OAuth2AuthorizationRequestCustomizers.withPkce();
        pkceCustomizer.accept(builder);

        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (attributes instanceof ServletRequestAttributes servletAttrs) {
            HttpServletRequest request = servletAttrs.getRequest();
            String prompt = request.getParameter(PARAM_PROMPT);
            if (prompt != null && !prompt.isBlank()) {
                builder.additionalParameters(params -> params.put(PARAM_PROMPT, prompt));
                if (prompt.contains(SellerOidcRoutes.PROMPT_SELECT_CONTEXT)) {
                    Optional<String> pendingAssignment = pendingContextSwitchStore.consume(request);
                    if (pendingAssignment.isPresent()) {
                        String assignmentId = pendingAssignment.get();
                        builder.additionalParameters(
                                params -> params.put(SellerOidcRoutes.PARAM_ASSIGNMENT_ID, assignmentId));
                    }
                }
            }
        }
    }
}
