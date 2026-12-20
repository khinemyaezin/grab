package com.grab.security.adapter.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;

import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

public final class ProblemDetailSecurityErrorWriter {

    private static final Logger log = Loggers.getLogger(ProblemDetailSecurityErrorWriter.class);
    private static final URI PROBLEM_TYPE = URI.create("urn:problem-type:internal-security-error");

    private final ObjectMapper objectMapper;

    public ProblemDetailSecurityErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = Objects.requireNonNull(objectMapper, "objectMapper is required");
    }

    public AuthenticationEntryPoint authenticationEntryPoint() {
        return (request, response, authException) -> {
            String requestUri = request.getRequestURI();
            String errorMessage = authException.getMessage();
            log.warn("Rejected unauthenticated internal request path={}: {}", requestUri, errorMessage);
            response.setHeader(HttpHeaders.WWW_AUTHENTICATE, "Bearer");
            writeProblem(
                    response,
                    HttpStatus.UNAUTHORIZED,
                    ErrorCategory.UNAUTHORIZED,
                    "sec.auth.unauthenticated",
                    "Authentication is required"
            );
        };
    }

    public AccessDeniedHandler accessDeniedHandler() {
        return (request, response, accessDeniedException) -> {
            String requestUri = request.getRequestURI();
            String errorMessage = accessDeniedException.getMessage();
            log.warn("Rejected unauthorized internal request path={}: {}", requestUri, errorMessage);
            writeProblem(
                    response,
                    HttpStatus.FORBIDDEN,
                    ErrorCategory.FORBIDDEN,
                    "sec.access.denied",
                    "Access is denied"
            );
        };
    }

    private void writeProblem(
            HttpServletResponse response,
            HttpStatus status,
            ErrorCategory category,
            String code,
            String detail
    ) throws IOException {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        String categoryName = category.name();
        problem.setType(PROBLEM_TYPE);
        problem.setTitle(categoryName);
        problem.setProperty("code", code);
        problem.setProperty("category", categoryName);
        int statusCode = status.value();
        String utf8 = StandardCharsets.UTF_8.name();
        response.setStatus(statusCode);
        response.setCharacterEncoding(utf8);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        OutputStream outputStream = response.getOutputStream();
        objectMapper.writeValue(outputStream, problem);
    }
}
