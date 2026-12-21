package com.merchant.domain.exception;

import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;

import java.util.Map;

public sealed interface MerchantDomainError extends MessageSource permits
        MerchantDomainError.InvalidField,
        MerchantDomainError.InvalidStatusTransition,
        MerchantDomainError.IncompleteProfile,
        MerchantDomainError.DuplicateOpenApplication,
        MerchantDomainError.DuplicateRegistration,
        MerchantDomainError.ApplicantAccessForbidden,
        MerchantDomainError.DuplicateSlug,
        MerchantDomainError.ReservedSlug,
        MerchantDomainError.SlugInCooldown,
        MerchantDomainError.InvalidStorefrontMedia,
        MerchantDomainError.StorefrontNotOwned,
        MerchantDomainError.DuplicateDefaultStorefront,
        MerchantDomainError.MerchantNotOperational,
        MerchantDomainError.InvalidStorefrontTransition,
        MerchantDomainError.StorefrontChannelAlreadyAttached,
        MerchantDomainError.CannotDemoteSoleAdmin,
        MerchantDomainError.CannotModifyPrimaryOwner,
        MerchantDomainError.DuplicateMerchantMember,
        MerchantDomainError.InvalidMemberStatusTransition,
        MerchantDomainError.InvitationExpired,
        MerchantDomainError.MemberNotFound,
        MerchantDomainError.TeamManagementNotSupported,
        MerchantDomainError.UnauthorizedMemberOperation,
        MerchantDomainError.AuthorityDelegationForbidden {

    record InvalidField(String field) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BAD_REQUEST; }
        public String code() { return "mer.domain.field_invalid"; }
        public Map<String, Object> args() { return Map.of("field", field); }
    }

    record InvalidStatusTransition(String currentStatus, String requestedStatus) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BUSINESS_RULE; }
        public String code() { return "mer.domain.status_transition_invalid"; }
        public Map<String, Object> args() {
            return Map.of("currentStatus", currentStatus, "requestedStatus", requestedStatus);
        }
    }

    record IncompleteProfile(String field) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BUSINESS_RULE; }
        public String code() { return "mer.domain.profile_incomplete"; }
        public Map<String, Object> args() { return Map.of("field", field); }
    }

    record DuplicateOpenApplication(String applicantUserId, String merchantType) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.CONFLICT; }
        public String code() { return "mer.domain.application.already_open"; }
        public Map<String, Object> args() {
            return Map.of("applicantUserId", applicantUserId, "merchantType", merchantType);
        }
    }

    record DuplicateRegistration(String countryCode, String registrationNumber) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.CONFLICT; }
        public String code() { return "mer.domain.registration.duplicate"; }
        public Map<String, Object> args() {
            return Map.of("countryCode", countryCode, "registrationNumber", registrationNumber);
        }
    }

    record ApplicantAccessForbidden(String merchantId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.FORBIDDEN; }
        public String code() { return "mer.domain.applicant_access_forbidden"; }
        public Map<String, Object> args() { return Map.of("merchantId", merchantId); }
    }

    record DuplicateSlug(String slug) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.CONFLICT; }
        public String code() { return "mer.domain.storefront.slug_duplicate"; }
        public Map<String, Object> args() { return Map.of("slug", slug); }
    }

    record ReservedSlug(String slug) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BAD_REQUEST; }
        public String code() { return "mer.domain.storefront.slug_reserved"; }
        public Map<String, Object> args() { return Map.of("slug", slug); }
    }

    record SlugInCooldown(String slug) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.CONFLICT; }
        public String code() { return "mer.domain.storefront.slug_in_cooldown"; }
        public Map<String, Object> args() { return Map.of("slug", slug); }
    }

    record InvalidStorefrontMedia(String detail) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BAD_REQUEST; }
        public String code() { return "mer.domain.storefront.media_invalid"; }
        public Map<String, Object> args() { return Map.of("detail", detail); }
    }

    record StorefrontNotOwned(String storefrontId, String merchantId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.NOT_FOUND; }
        public String code() { return "mer.domain.storefront.not_owned"; }
        public Map<String, Object> args() { return Map.of("storefrontId", storefrontId, "merchantId", merchantId); }
    }

    record DuplicateDefaultStorefront(String merchantId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.CONFLICT; }
        public String code() { return "mer.domain.storefront.default_duplicate"; }
        public Map<String, Object> args() { return Map.of("merchantId", merchantId); }
    }

    record MerchantNotOperational(String merchantId, String status) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BUSINESS_RULE; }
        public String code() { return "mer.domain.merchant_not_operational"; }
        public Map<String, Object> args() { return Map.of("merchantId", merchantId, "status", status); }
    }

    record InvalidStorefrontTransition(String currentStatus, String requestedStatus) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BUSINESS_RULE; }
        public String code() { return "mer.domain.storefront.status_transition_invalid"; }
        public Map<String, Object> args() {
            return Map.of("currentStatus", currentStatus, "requestedStatus", requestedStatus);
        }
    }

    record StorefrontChannelAlreadyAttached(String storefrontId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.CONFLICT; }
        public String code() { return "mer.domain.storefront.channel_already_attached"; }
        public Map<String, Object> args() {
            return Map.of("storefrontId", storefrontId);
        }
    }

    record CannotDemoteSoleAdmin(String merchantId, String memberId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BUSINESS_RULE; }
        public String code() { return "mer.domain.member.cannot_demote_sole_admin"; }
        public Map<String, Object> args() {
            return Map.of("merchantId", merchantId, "memberId", memberId);
        }
    }

    record CannotModifyPrimaryOwner(String merchantId, String memberId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.FORBIDDEN; }
        public String code() { return "mer.domain.member.cannot_modify_primary_owner"; }
        public Map<String, Object> args() {
            return Map.of("merchantId", merchantId, "memberId", memberId);
        }
    }

    record DuplicateMerchantMember(String merchantId, String userId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.CONFLICT; }
        public String code() { return "mer.domain.member.duplicate"; }
        public Map<String, Object> args() {
            return Map.of("merchantId", merchantId, "userId", userId);
        }
    }

    record InvalidMemberStatusTransition(String currentStatus, String requestedStatus) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BUSINESS_RULE; }
        public String code() { return "mer.domain.member.status_transition_invalid"; }
        public Map<String, Object> args() {
            return Map.of("currentStatus", currentStatus, "requestedStatus", requestedStatus);
        }
    }

    record InvitationExpired(String memberId, String expiresAt) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.BUSINESS_RULE; }
        public String code() { return "mer.domain.member.invitation_expired"; }
        public Map<String, Object> args() {
            return Map.of("memberId", memberId, "expiresAt", String.valueOf(expiresAt));
        }
    }

    record MemberNotFound(String memberId) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.NOT_FOUND; }
        public String code() { return "mer.domain.member.not_found"; }
        public Map<String, Object> args() {
            return Map.of("memberId", memberId);
        }
    }

    record TeamManagementNotSupported(String merchantId, String merchantType) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.FORBIDDEN; }
        public String code() { return "mer.domain.team_management_not_supported"; }
        public Map<String, Object> args() {
            return Map.of("merchantId", merchantId, "merchantType", merchantType);
        }
    }

    record UnauthorizedMemberOperation(String actorId, String operation) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.FORBIDDEN; }
        public String code() { return "mer.domain.member.operation_unauthorized"; }
        public Map<String, Object> args() {
            return Map.of("actorId", actorId, "operation", operation);
        }
    }

    record AuthorityDelegationForbidden(String authorityCode) implements MerchantDomainError {
        public ErrorCategory kind() { return ErrorCategory.FORBIDDEN; }
        public String code() { return "mer.domain.role.authority_delegation_forbidden"; }
        public Map<String, Object> args() {
            return Map.of("authorityCode", authorityCode);
        }
    }
}
