package com.grab.service.authorizationserver.domain.exception;

import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;

import java.util.Map;

public sealed interface AuthorizationDomainError extends MessageSource permits
        AuthorizationDomainError.InvalidEmail,
        AuthorizationDomainError.InvalidUsername,
        AuthorizationDomainError.InvalidPassword,
        AuthorizationDomainError.EmailAlreadyExists,
        AuthorizationDomainError.UsernameAlreadyExists,
        AuthorizationDomainError.InvalidCredentials,
        AuthorizationDomainError.AccountDisabled,
        AuthorizationDomainError.AccountNotFound,
        AuthorizationDomainError.InvalidContextSelection,
        AuthorizationDomainError.ProvisioningUnavailable,
        AuthorizationDomainError.ContextSyncUnavailable {

    record InvalidEmail(String email) implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "authz.domain.email.invalid";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("email", email == null ? "" : email);
        }
    }

    record InvalidUsername(String username) implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "authz.domain.username.invalid";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("username", username == null ? "" : username);
        }
    }

    record InvalidPassword(String reason) implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "authz.domain.password.invalid";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("reason", reason);
        }
    }

    record EmailAlreadyExists(String email) implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.CONFLICT;
        }

        @Override
        public String code() {
            return "authz.domain.email.already_exists";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("email", email);
        }
    }

    record UsernameAlreadyExists(String username) implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.CONFLICT;
        }

        @Override
        public String code() {
            return "authz.domain.username.already_exists";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("username", username);
        }
    }

    record InvalidCredentials() implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.UNAUTHORIZED;
        }

        @Override
        public String code() {
            return "authz.domain.credentials.invalid";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record AccountDisabled() implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "authz.domain.account.disabled";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record AccountNotFound(String userId) implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.NOT_FOUND;
        }

        @Override
        public String code() {
            return "authz.domain.account.not_found";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("userId", userId == null ? "" : userId);
        }
    }

    record InvalidContextSelection(String assignmentId) implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "authz.domain.context.selection_invalid";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("assignmentId", assignmentId == null ? "" : assignmentId);
        }
    }

    record ProvisioningUnavailable() implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.INTERNAL;
        }

        @Override
        public String code() {
            return "authz.domain.provisioning.unavailable";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }

    record ContextSyncUnavailable() implements AuthorizationDomainError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.INTERNAL;
        }

        @Override
        public String code() {
            return "authz.domain.context_sync.unavailable";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of();
        }
    }
}
