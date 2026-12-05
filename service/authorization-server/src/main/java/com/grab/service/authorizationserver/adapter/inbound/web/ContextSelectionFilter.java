package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.core.user.ContextSelectionService;
import com.grab.service.authorizationserver.core.user.SelectedContext;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.savedrequest.RequestCache;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

public class ContextSelectionFilter extends OncePerRequestFilter {
    public static final String PARAM_ASSIGNMENT_ID = "assignment_id";

    private static final String AUTHORIZE_PATH = "/oauth2/authorize";
    private static final String SELECT_CONTEXT_PATH = "/oauth2/select-context";
    private static final String PROMPT_SELECT_CONTEXT = "select_context";

    private final ContextSelectionService contextService;
    private final SelectedContextSessionStore sessionStore;
    private final RequestCache requestCache;

    public ContextSelectionFilter(ContextSelectionService contextService,
                                  SelectedContextSessionStore sessionStore,
                                  RequestCache requestCache) {
        this.contextService = contextService;
        this.sessionStore = sessionStore;
        this.requestCache = requestCache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String path = request.getServletPath();
        SecurityContext securityContext = SecurityContextHolder.getContext();
        Authentication auth = securityContext.getAuthentication();
        boolean isAuthorizePath = AUTHORIZE_PATH.equals(path);
        boolean isAuthenticated = auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal());

        if (isAuthorizePath && isAuthenticated) {
            boolean justSelected = sessionStore.consumeJustSelected(request);
            if (justSelected) {
                filterChain.doFilter(request, response);
                return;
            }

            String prompt = request.getParameter("prompt");
            if (prompt != null && prompt.contains(PROMPT_SELECT_CONTEXT)) {
                sessionStore.clear(request);
            }

            Optional<SelectedContext> existing = sessionStore.find(request);
            if (existing.isEmpty()) {
                String iamUserId = auth.getName();
                String requestedAssignmentId = request.getParameter(PARAM_ASSIGNMENT_ID);
                Optional<SelectedContext> resolved =
                        contextService.resolveAutomaticOrRequested(iamUserId, requestedAssignmentId);
                if (resolved.isPresent()) {
                    SelectedContext selected = resolved.get();
                    sessionStore.save(request, selected);
                } else {
                    requestCache.saveRequest(request, response);
                    String contextPath = request.getContextPath();
                    String redirectUrl = contextPath + SELECT_CONTEXT_PATH;
                    response.sendRedirect(redirectUrl);
                    return;
                }
            }
        }

        filterChain.doFilter(request, response);
    }
}
