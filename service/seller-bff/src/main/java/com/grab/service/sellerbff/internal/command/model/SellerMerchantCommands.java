package com.grab.service.sellerbff.internal.command.model;

import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.CreateRoleRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RoleOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontMediaUploadOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.UpdateRoleRecord;
import com.grab.framework.cqrs.command.Command;

import java.time.Instant;

public final class SellerMerchantCommands {

    private SellerMerchantCommands() {}

    public record StartSellerMerchantApplicationCommand(
            String actorId,
            String businessType,
            String displayName,
            String primaryMarketCountryCode
    ) implements Command<MerchantOutboundResult> {}

    public record SubmitSellerMerchantApplicationCommand(
            String applicationId,
            String actorId
    ) implements Command<MerchantOutboundResult> {}

    public record UpdateSellerMerchantProfileCommand(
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
    ) implements Command<MerchantOutboundResult> {}

    public record CreateSellerStorefrontCommand(
            String merchantId,
            String name,
            String slug
    ) implements Command<StorefrontOutboundResult> {}

    public record UpdateSellerStorefrontCommand(
            String merchantId,
            String storefrontId,
            String name,
            String slug,
            String bio,
            String logoStorageKey,
            String bannerStorageKey
    ) implements Command<StorefrontOutboundResult> {}

    public record CreateSellerStorefrontMediaUploadCommand(
            String merchantId,
            String storefrontId,
            String mediaType,
            String filename,
            String contentType,
            Long sizeBytes
    ) implements Command<StorefrontMediaUploadOutboundResult> {}

    public record ActivateSellerStorefrontCommand(
            String merchantId,
            String storefrontId
    ) implements Command<StorefrontOutboundResult> {}

    public record SuspendSellerStorefrontCommand(
            String merchantId,
            String storefrontId,
            String reason
    ) implements Command<StorefrontOutboundResult> {}

    public record ReactivateSellerStorefrontCommand(
            String merchantId,
            String storefrontId
    ) implements Command<StorefrontOutboundResult> {}

    public record CloseSellerStorefrontCommand(
            String merchantId,
            String storefrontId,
            String reason
    ) implements Command<StorefrontOutboundResult> {}

    public record InviteSellerMerchantMemberCommand(
            String merchantId,
            String actorId,
            String targetUserId,
            String targetEmail,
            String role,
            Instant expiresAt,
            String scopeKey,
            String scopeId
    ) implements Command<MerchantMemberOutboundResult> {}

    public record CreateRoleCommand(
            String merchantId,
            CreateRoleRecord request
    ) implements Command<RoleOutboundResult> {}

    public record UpdateRoleCommand(
            String merchantId,
            String roleCode,
            UpdateRoleRecord request
    ) implements Command<RoleOutboundResult> {}

    public record RemoveRoleCommand(
            String merchantId,
            String roleCode,
            String scopeKey,
            String scopeId
    ) implements Command<Void> {}

    public record AcceptSellerMerchantInvitationCommand(
            String merchantId,
            String memberId,
            String actorId
    ) implements Command<MerchantMemberOutboundResult> {}

    public record AcceptSellerMerchantInvitationByTokenCommand(
            String invitationId,
            String acceptanceToken
    ) implements Command<MerchantMemberOutboundResult> {}

    public record UpdateSellerMerchantMemberRoleCommand(
            String merchantId,
            String memberId,
            String actorId,
            String newRole
    ) implements Command<MerchantMemberOutboundResult> {}

    public record RemoveSellerMerchantMemberCommand(
            String merchantId,
            String memberId,
            String actorId
    ) implements Command<MerchantMemberOutboundResult> {}

    public record ApproveSellerMerchantCommand(
            String merchantId,
            String actorId
    ) implements Command<MerchantOutboundResult> {}

    public record RejectSellerMerchantCommand(
            String merchantId,
            String actorId,
            String reason
    ) implements Command<MerchantOutboundResult> {}

    public record RequestSellerMerchantChangesCommand(
            String merchantId,
            String actorId,
            String comments
    ) implements Command<MerchantOutboundResult> {}

    public record SuspendSellerMerchantCommand(
            String merchantId,
            String actorId,
            String reason
    ) implements Command<MerchantOutboundResult> {}

    public record ReactivateSellerMerchantCommand(
            String merchantId,
            String actorId
    ) implements Command<MerchantOutboundResult> {}

    public record CloseSellerMerchantCommand(
            String merchantId,
            String actorId
    ) implements Command<MerchantOutboundResult> {}
}

