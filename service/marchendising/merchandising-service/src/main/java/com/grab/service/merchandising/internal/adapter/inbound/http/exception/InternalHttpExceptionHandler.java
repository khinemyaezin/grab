package com.grab.service.merchandising.internal.adapter.inbound.http.exception;

import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;

@RestControllerAdvice(basePackages = {"com.grab.service.merchandising"})
public class InternalHttpExceptionHandler {

    private static final Logger log = Loggers.getLogger(InternalHttpExceptionHandler.class);
    private static final URI PROBLEM_TYPE = URI.create("urn:problem-type:merchandising-domain-error");

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomainException(DomainException ex) {
        MessageSource source = ex.getMessageSource();
        HttpStatus status = mapCategoryToStatus(source != null ? source.kind() : ErrorCategory.INTERNAL);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        problem.setType(PROBLEM_TYPE);
        if (source != null) {
            problem.setTitle(source.kind().name());
            problem.setProperty("code", source.code());
            problem.setProperty("category", source.kind().name());
            if (source.args() != null) {
                problem.setProperty("args", source.args());
            }
        }
        return ResponseEntity.status(status).body(problem);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ProblemDetail> handleMalformedBody(HttpMessageNotReadableException ex) {
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCategory.BAD_REQUEST, "shr.http.malformed_json",
                ex.getMostSpecificCause().getMessage());
    }

    @ExceptionHandler({
            MissingServletRequestParameterException.class,
            MissingRequestHeaderException.class,
            MethodArgumentTypeMismatchException.class,
            MethodArgumentNotValidException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<ProblemDetail> handleBadRequest(Exception ex) {
        return buildProblem(HttpStatus.BAD_REQUEST, ErrorCategory.BAD_REQUEST, "shr.http.bad_request",
                ex.getMessage());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ProblemDetail> handleAccessDenied(AccessDeniedException ex) {
        return buildProblem(HttpStatus.FORBIDDEN, ErrorCategory.FORBIDDEN, "sec.access.denied",
                ex.getMessage());
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ProblemDetail> handleAuthenticationException(AuthenticationException ex) {
        return buildProblem(HttpStatus.UNAUTHORIZED, ErrorCategory.UNAUTHORIZED, "sec.auth.unauthenticated",
                ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
        log.error("Unhandled internal HTTP error: {}", ex.getMessage(), ex);
        return buildProblem(HttpStatus.INTERNAL_SERVER_ERROR, ErrorCategory.INTERNAL, "shr.http.internal_error",
                "Internal service error");
    }

    private ResponseEntity<ProblemDetail> buildProblem(
            HttpStatus status,
            ErrorCategory category,
            String code,
            String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail != null ? detail : status.getReasonPhrase());
        problem.setType(PROBLEM_TYPE);
        problem.setTitle(category.name());
        problem.setProperty("code", code);
        problem.setProperty("category", category.name());
        return ResponseEntity.status(status).body(problem);
    }

    private HttpStatus mapCategoryToStatus(ErrorCategory category) {
        if (category == null) {
            return HttpStatus.BAD_REQUEST;
        }
        return switch (category) {
            case NOT_FOUND -> HttpStatus.NOT_FOUND;
            case BUSINESS_RULE -> HttpStatus.UNPROCESSABLE_ENTITY;
            case CONFLICT -> HttpStatus.CONFLICT;
            case UNAUTHORIZED -> HttpStatus.UNAUTHORIZED;
            case FORBIDDEN -> HttpStatus.FORBIDDEN;
            case BAD_REQUEST -> HttpStatus.BAD_REQUEST;
            case INTERNAL -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }
}
