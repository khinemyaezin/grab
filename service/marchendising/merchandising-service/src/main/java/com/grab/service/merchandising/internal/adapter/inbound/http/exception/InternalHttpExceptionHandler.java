package com.grab.service.merchandising.internal.adapter.inbound.http.exception;

import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.net.URI;

@RestControllerAdvice(basePackages = {"com.grab.service.merchandising"})
public class InternalHttpExceptionHandler {

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ProblemDetail> handleDomainException(DomainException ex) {
        MessageSource source = ex.getMessageSource();
        HttpStatus status = mapCategoryToStatus(source != null ? source.kind() : ErrorCategory.INTERNAL);
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, ex.getMessage());
        problem.setType(URI.create("urn:problem-type:merchandising-domain-error"));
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
