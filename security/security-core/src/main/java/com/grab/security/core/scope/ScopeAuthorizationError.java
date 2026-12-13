package com.grab.security.core.scope;

import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;

import java.util.Map;
import java.util.Objects;

public sealed interface ScopeAuthorizationError extends MessageSource permits
        ScopeAuthorizationError.ActorMissing,
        ScopeAuthorizationError.ContextMissing,
        ScopeAuthorizationError.ScopeDenied {

    record ActorMissing() implements ScopeAuthorizationError {

        @Override
        public ErrorCategory kind() {
            return ErrorCategory.UNAUTHORIZED;
        }

        @Override
        public String code() {
            return "sec.scope.actor_missing";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record ContextMissing() implements ScopeAuthorizationError {

        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "sec.scope.context_missing";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record ScopeDenied(String reason, Map<String, Object> details) implements ScopeAuthorizationError {

        public ScopeDenied {
            Objects.requireNonNull(reason, "reason is required");
            details = details == null ? Map.of() : Map.copyOf(details);
        }

        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "sec.scope.denied";
        }

        @Override
        public Map<String, Object> args() {
            return details;
        }
    }
}
