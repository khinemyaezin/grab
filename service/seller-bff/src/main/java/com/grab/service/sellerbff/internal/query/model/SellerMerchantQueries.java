package com.grab.service.sellerbff.internal.query.model;

import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.AuthorityOptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.BusinessMerchantApplicationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.C2CApplicationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantInvitationOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantMemberOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RolePageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.StorefrontOutboundResult;
import com.grab.framework.cqrs.query.Query;

import java.util.List;
import java.util.Optional;

public final class SellerMerchantQueries {

    private SellerMerchantQueries() {}

    public record GetMyMerchantApplicationQuery(
            String applicationId
    ) implements Query<Optional<MerchantOutboundResult>> {}

    public record GetSellerMerchantQuery(
            String merchantId,
            String actorId
    ) implements Query<Optional<MerchantOutboundResult>> {}

    public record ListMySellerMerchantsQuery(
            String actorId
    ) implements Query<List<MerchantOutboundResult>> {}

    public record StorefrontOverviewResult(
            StorefrontOutboundResult storefront,
            String sellerType,
            String merchantStatus,
            String salesChannelName,
            String currencyCode
    ) {}

    public record GetSellerStorefrontQuery(
            String merchantId,
            String storefrontId
    ) implements Query<Optional<StorefrontOverviewResult>> {}

    public record ListSellerStorefrontsQuery(
            String merchantId
    ) implements Query<List<StorefrontOverviewResult>> {}

    public record ListSellerMerchantMembersQuery(
            String merchantId
    ) implements Query<List<MerchantMemberOutboundResult>> {}

    public record ListMyPendingMerchantInvitationsQuery()
            implements Query<List<MerchantInvitationOutboundResult>> {}

    public record ListSellerMerchantReviewQueueQuery(
            String status
    ) implements Query<List<MerchantOutboundResult>> {}

    public record GetC2CApplicationQuery(
            String applicantUserId
    ) implements Query<C2CApplicationOutboundResult> {}

    public record GetBusinessMerchantApplicationQuery(
            String applicantUserId
    ) implements Query<BusinessMerchantApplicationOutboundResult> {}

    public record ListRolesQuery(
            String merchantId,
            String name,
            int page,
            int size,
            String scopeKey,
            String scopeId
    ) implements Query<RolePageOutboundResult> {}

    public record ListAssignableMerchantAuthoritiesQuery(
            String merchantId
    ) implements Query<List<AuthorityOptionOutboundResult>> {}
}

