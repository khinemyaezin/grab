package com.grab.service.sellerbff.internal.adapter.outbound.http;

import com.grab.framework.exception.DownstreamServiceException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.RemoteDomainException;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.ClientResponse;
import org.springframework.web.reactive.function.client.WebClientRequestException;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Mono;

import java.util.Collections;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

@Component
public class WebClientExecutor {

    private static final Logger log = Loggers.getLogger(WebClientExecutor.class);

    public <T> T call(String serviceName, Supplier<Mono<T>> action) {
        try {
            return action.get()
                    .onErrorMap(throwable -> translateError(serviceName, throwable))
                    .block();
        } catch (RemoteDomainException | DownstreamServiceException e) {
            throw e;
        } catch (RuntimeException e) {
            Throwable translated = translateError(serviceName, e);
            if (translated instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new DownstreamServiceException(serviceName, e);
        }
    }

    public <T> Optional<T> callOptional(String serviceName, Supplier<Mono<T>> action) {
        try {
            T value = action.get()
                    .onErrorResume(WebClientResponseException.NotFound.class, ex -> Mono.empty())
                    .onErrorResume(ex -> ex instanceof RemoteDomainException rde
                            && rde.getMessageSource().kind() == ErrorCategory.NOT_FOUND
                            ? Mono.empty()
                            : Mono.error(ex))
                    .onErrorMap(throwable -> translateError(serviceName, throwable))
                    .block();
            return Optional.ofNullable(value);
        } catch (RemoteDomainException e) {
            if (e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return Optional.empty();
            }
            throw e;
        } catch (DownstreamServiceException e) {
            throw e;
        } catch (RuntimeException e) {
            Throwable translated = translateError(serviceName, e);
            if (translated instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new DownstreamServiceException(serviceName, e);
        }
    }

    public void run(String serviceName, Supplier<Mono<Void>> action) {
        call(serviceName, action);
    }

    public Mono<? extends Throwable> toRemoteError(String serviceName, ClientResponse response) {
        return response.bodyToMono(ProblemDetail.class)
                .defaultIfEmpty(ProblemDetail.forStatus(response.statusCode()))
                .map(problem -> {
                    if (response.statusCode().is5xxServerError()) {
                        log.error("Downstream HTTP 5xx from service={}: status={} detail={}",
                                serviceName, response.statusCode(), problem.getDetail());
                        return new DownstreamServiceException(
                                serviceName,
                                "Downstream service unavailable: " + serviceName
                        );
                    }
                    ErrorCategory category = resolveCategory(response.statusCode().value(), problem);
                    String code = extractStringProperty(problem, "code", "shr.downstream.error");
                    Map<String, Object> args = extractArgs(problem);
                    String detail = problem.getDetail() != null ? problem.getDetail() : "Downstream domain error";
                    return new RemoteDomainException(category, code, args, detail);
                });
    }

    private Throwable translateError(String serviceName, Throwable throwable) {
        if (throwable instanceof RemoteDomainException || throwable instanceof DownstreamServiceException) {
            return throwable;
        }
        if (throwable instanceof WebClientResponseException responseEx) {
            if (responseEx.getStatusCode().is5xxServerError()) {
                log.error("Downstream HTTP 5xx from service={}: {}", serviceName, responseEx.getMessage(), responseEx);
                return new DownstreamServiceException(serviceName, responseEx);
            }
            ProblemDetail problem = responseEx.getResponseBodyAs(ProblemDetail.class);
            ErrorCategory category = resolveCategory(responseEx.getStatusCode().value(), problem);
            String code = extractStringProperty(problem, "code", "shr.downstream.error");
            Map<String, Object> args = extractArgs(problem);
            String detail = (problem != null && problem.getDetail() != null)
                    ? problem.getDetail()
                    : responseEx.getMessage();
            return new RemoteDomainException(category, code, args, detail);
        }
        if (throwable instanceof WebClientRequestException) {
            log.error("HTTP transport failure for service={}: {}", serviceName, throwable.getMessage(), throwable);
            return new DownstreamServiceException(serviceName, throwable);
        }
        log.error("Unexpected HTTP client failure for service={}: {}", serviceName, throwable.getMessage(), throwable);
        return new DownstreamServiceException(serviceName, throwable);
    }

    private ErrorCategory resolveCategory(int status, ProblemDetail problem) {
        if (problem != null && problem.getProperties() != null) {
            Object rawCategory = problem.getProperties().get("category");
            if (rawCategory instanceof String categoryName) {
                try {
                    return ErrorCategory.valueOf(categoryName);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return switch (HttpStatus.resolve(status)) {
            case NOT_FOUND -> ErrorCategory.NOT_FOUND;
            case CONFLICT -> ErrorCategory.CONFLICT;
            case UNPROCESSABLE_ENTITY -> ErrorCategory.BUSINESS_RULE;
            case UNAUTHORIZED -> ErrorCategory.UNAUTHORIZED;
            case FORBIDDEN -> ErrorCategory.FORBIDDEN;
            case BAD_REQUEST -> ErrorCategory.BAD_REQUEST;
            case null, default -> ErrorCategory.INTERNAL;
        };
    }

    private String extractStringProperty(ProblemDetail problem, String key, String defaultValue) {
        if (problem == null || problem.getProperties() == null) {
            return defaultValue;
        }
        Object value = problem.getProperties().get(key);
        return value instanceof String s && !s.isBlank() ? s : defaultValue;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> extractArgs(ProblemDetail problem) {
        if (problem == null || problem.getProperties() == null) {
            return Collections.emptyMap();
        }
        Object rawArgs = problem.getProperties().get("args");
        if (rawArgs instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return Collections.emptyMap();
    }
}
