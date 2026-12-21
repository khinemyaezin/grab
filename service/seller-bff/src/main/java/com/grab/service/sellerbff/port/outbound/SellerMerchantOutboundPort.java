package com.grab.service.sellerbff.port.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Seller Outbound Port for Merchant onboarding, storefronts, and team members.
 */
public interface SellerMerchantOutboundPort {

    MerchantOutboundResult startApplication(StartApplicationRecord record);

    MerchantOutboundResult submitApplication(String applicationId, String actorId);

    Optional<MerchantOutboundResult> findMyApplicationById(String applicationId);

    Optional<MerchantOutboundResult> findMerchantById(String merchantId, String actorId);

    List<MerchantOutboundResult> listMyMerchants(String actorId);

    MerchantOutboundResult updateProfile(UpdateProfileRecord record);

    StorefrontOutboundResult createStorefront(CreateStorefrontRecord record);

    Optional<StorefrontOutboundResult> findStorefrontById(String merchantId, String storefrontId);

    List<StorefrontOutboundResult> listStorefronts(String merchantId);

    StorefrontOutboundResult updateStorefront(UpdateStorefrontRecord record);

    StorefrontMediaUploadOutboundResult createStorefrontMediaUpload(CreateStorefrontMediaUploadRecord record);

    StorefrontOutboundResult activateStorefront(String merchantId, String storefrontId);

    StorefrontOutboundResult suspendStorefront(String merchantId, String storefrontId, String reason);

    StorefrontOutboundResult reactivateStorefront(String merchantId, String storefrontId);

    StorefrontOutboundResult closeStorefront(String merchantId, String storefrontId, String reason);

    MerchantMemberOutboundResult inviteMember(InviteMemberRecord record);

    MerchantMemberOutboundResult acceptInvitation(String merchantId, String memberId, String actorId);

    MerchantMemberOutboundResult acceptInvitationByToken(String invitationId, String acceptanceToken);

    MerchantMemberOutboundResult updateMemberRole(UpdateMemberRoleRecord record);

    MerchantMemberOutboundResult removeMember(String merchantId, String memberId, String actorId);

    List<MerchantMemberOutboundResult> listMembers(String merchantId);

    List<MerchantInvitationOutboundResult> listMyPendingInvitations();

    RoleOutboundResult createRole(String merchantId, CreateRoleRecord request);

    RoleOutboundResult updateRole(String merchantId, String roleCode, UpdateRoleRecord request);

    void removeRole(String merchantId, String roleCode, String scopeKey, String scopeId);

    RolePageOutboundResult listRoles(
            String merchantId, String name, int page, int size, String scopeKey, String scopeId
    );

    List<AuthorityOptionOutboundResult> listAssignableMerchantAuthorities(String merchantId);

    MerchantOutboundResult approveMerchant(String merchantId, String actorId);

    MerchantOutboundResult rejectMerchant(String merchantId, String actorId, String reason);

    MerchantOutboundResult requestChanges(String merchantId, String actorId, String comments);

    MerchantOutboundResult suspendMerchant(String merchantId, String actorId, String reason);

    MerchantOutboundResult reactivateMerchant(String merchantId, String actorId);

    MerchantOutboundResult closeMerchant(String merchantId, String actorId);

    List<MerchantOutboundResult> listReviewQueue(String status);

    C2CApplicationOutboundResult getC2CApplication(String applicantUserId);

    BusinessMerchantApplicationOutboundResult getBusinessApplication(String applicantUserId);

    record StartApplicationRecord(
            String actorId,
            String businessType,
            String displayName,
            String primaryMarketCountryCode
    ) {}

    record UpdateProfileRecord(
            String merchantId,
            String actorId,
            String legalName,
            String displayName,
            String registrationCountryCode,
            String registrationNumber,
            String contactEmail,
            String contactPhone,
            String addressLine1,
            String addressLine2,
            String addressCity,
            String addressRegion,
            String addressPostalCode,
            String addressCountryCode
    ) {}

    record CreateStorefrontRecord(
            String merchantId,
            String name,
            String slug
    ) {}

    record UpdateStorefrontRecord(
            String merchantId,
            String storefrontId,
            String name,
            String slug,
            String bio,
            String logoStorageKey,
            String bannerStorageKey
    ) {}

    record CreateStorefrontMediaUploadRecord(
            String merchantId,
            String storefrontId,
            String mediaType,
            String filename,
            String contentType,
            Long sizeBytes
    ) {}

    record StorefrontMediaUploadOutboundResult(
            String url,
            String method,
            Map<String, String> requiredHeaders,
            String storageKey,
            Instant expiresAt
    ) {}

    record InviteMemberRecord(
            String merchantId,
            String actorId,
            String targetUserId,
            String targetEmail,
            String role,
            Instant expiresAt,
            String scopeKey,
            String scopeId
    ) {}

    record CreateRoleRecord(
            String code,
            String name,
            String description,
            Set<String> authorityCodes,
            String scopeKey,
            String scopeId
    ) {}

    record UpdateRoleRecord(
            String name,
            String description,
            boolean active,
            Set<String> authorityCodes,
            String scopeKey,
            String scopeId
    ) {}

    record RoleOutboundResult(
            String code,
            String name,
            String description,
            String kind,
            boolean active,
            boolean assignable,
            Set<String> authorities
    ) {}

    record RolePageOutboundResult(
            List<RoleOutboundResult> content,
            int page,
            int size,
            long totalElements
    ) {}

    record AuthorityOptionOutboundResult(
            String code,
            String moduleKey,
            String name,
            String description
    ) {}

    record UpdateMemberRoleRecord(
            String merchantId,
            String memberId,
            String actorId,
            String newRole
    ) {}

    record MerchantOutboundResult(
            String merchantId,
            String businessType,
            String status,
            String legalName,
            String displayName,
            Instant createdAt,
            Instant updatedAt
    ) {}

    record StorefrontOutboundResult(
            String storefrontId,
            String merchantId,
            String salesChannelId,
            String name,
            String slug,
            String bio,
            String logoStorageKey,
            String logoUrl,
            String bannerStorageKey,
            String bannerUrl,
            String status,
            boolean defaultStorefront,
            String lifecycleReason,
            Instant createdAt,
            Instant updatedAt,
            long version
    ) {}

    record MerchantMemberOutboundResult(
            String memberId,
            String merchantId,
            String userId,
            String email,
            String role,
            String status,
            String invitedBy,
            Instant invitationExpiresAt,
            Instant joinedAt,
            Instant createdAt,
            Instant updatedAt,
            long version
    ) {
        public MerchantMemberOutboundResult(
                String memberId,
                String merchantId,
                String userId,
                String role,
                String status,
                String invitedBy,
                Instant invitationExpiresAt,
                Instant joinedAt,
                Instant createdAt,
                Instant updatedAt,
                long version
        ) {
            this(memberId, merchantId, userId, null, role, status, invitedBy, invitationExpiresAt, joinedAt, createdAt, updatedAt, version);
        }
    }

    record MerchantInvitationOutboundResult(
            String memberId,
            String merchantId,
            String merchantDisplayName,
            String merchantType,
            String userId,
            String role,
            String status,
            String invitedBy,
            Instant invitationExpiresAt,
            Instant createdAt
    ) {}

    record C2CApplicationOutboundResult(
            String merchantId,
            String applicantUserId,
            String type,
            String status,
            String primaryMarketCountryCode,
            String legalName,
            String displayName,
            String contactEmail,
            String contactPhone,
            String addressLine1,
            String addressLine2,
            String addressCity,
            String addressRegion,
            String addressPostalCode,
            String addressCountryCode,
            String lifecycleReason,
            boolean completedContactInfo,
            boolean completedBasicInfo,
            boolean completedAddressInfo
    ) {}

    record BusinessMerchantApplicationOutboundResult(
            String merchantId,
            String applicantUserId,
            String type,
            String status,
            String primaryMarketCountryCode,
            String legalName,
            String displayName,
            String contactEmail,
            String contactPhone,
            String registrationCountryCode,
            String registrationNumber,
            String lifecycleReason,
            boolean completedContactInfo,
            boolean completedBasicInfo,
            boolean completedBusinessRegistration
    ) {}
}
