package com.merchant.application.exception;

import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;

import java.util.Map;

public sealed interface MerchantServiceError extends MessageSource permits
        MerchantServiceError.MerchantNotFound,
        MerchantServiceError.MerchantScopeForbidden,
        MerchantServiceError.ApplicantAccessForbidden,
        MerchantServiceError.StorefrontNotFound,
        MerchantServiceError.MemberNotFound,
        MerchantServiceError.UnauthorizedMemberOperation,
        MerchantServiceError.PrimaryMarketRegionUnavailable,
        MerchantServiceError.UserNotFoundByEmail,
        MerchantServiceError.MerchantRoleNotFound,
        MerchantServiceError.AuthorityDelegationForbidden {

    record MerchantNotFound(String merchantId) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.NOT_FOUND;
        }

        @Override
        public String code() {
            return "mer.service.account.not_found";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("merchantId", merchantId);
        }
    }

    record MerchantScopeForbidden(String scopeKey, String scopeId)
            implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "mer.service.scope.forbidden";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of(
                    "scopeKey", scopeKey,
                    "scopeId", scopeId
            );
        }
    }

    record ApplicantAccessForbidden(String merchantId) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "mer.service.applicant.forbidden";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("merchantId", merchantId);
        }
    }

    record StorefrontNotFound(String storefrontId) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.NOT_FOUND;
        }

        @Override
        public String code() {
            return "mer.service.storefront.not_found";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("storefrontId", storefrontId);
        }
    }

    record MemberNotFound(String memberId) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.NOT_FOUND;
        }

        @Override
        public String code() {
            return "mer.service.member.not_found";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("memberId", memberId);
        }
    }

    record UnauthorizedMemberOperation(String actorId, String operation) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "mer.service.member.unauthorized";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("actorId", actorId, "operation", operation);
        }
    }

    record PrimaryMarketRegionUnavailable(String countryCode) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "mer.service.primary_market.region_unavailable";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("countryCode", countryCode == null ? "" : countryCode);
        }
    }

    record UserNotFoundByEmail(String email) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.NOT_FOUND;
        }

        @Override
        public String code() {
            return "mer.service.member.user_not_found_by_email";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("email", email == null ? "" : email);
        }
    }

    record MerchantRoleNotFound(String roleCode) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.BAD_REQUEST;
        }

        @Override
        public String code() {
            return "mer.service.member.role_not_found";
        }

        @Override
        public Map<String, Object> args() {
            return Map.of("roleCode", roleCode == null ? "" : roleCode);
        }
    }

    record AuthorityDelegationForbidden(String authority) implements MerchantServiceError {
        @Override
        public ErrorCategory kind() {
            return ErrorCategory.FORBIDDEN;
        }

        @Override
        public String code() {
            return "mer.service.role.authority_delegation_forbidden";
        }

        @Override
        public Map<String, Object> args() {
            String safeAuthority = authority == null ? "" : authority;
            return Map.of("authority", safeAuthority);
        }
    }
}
