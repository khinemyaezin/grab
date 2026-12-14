package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.CurrentUserProfileResult;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.MerchantOutboundResult;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.stereotype.Component;

import java.util.Objects;
import java.util.Optional;

@Component
public class GetCurrentUserProfileQueryHandler
        implements QueryHandler<GetCurrentUserProfileQuery, Optional<CurrentUserProfileResult>> {

    private final SellerIdentityAdminOutboundPort identityAdminOutboundPort;
    private final SellerMerchantOutboundPort merchantOutboundPort;

    public GetCurrentUserProfileQueryHandler(
            SellerIdentityAdminOutboundPort identityAdminOutboundPort,
            SellerMerchantOutboundPort merchantOutboundPort
    ) {
        this.identityAdminOutboundPort = Objects.requireNonNull(
                identityAdminOutboundPort,
                "identityAdminOutboundPort is required"
        );
        this.merchantOutboundPort = Objects.requireNonNull(
                merchantOutboundPort,
                "merchantOutboundPort is required"
        );
    }

    @Override
    public Optional<CurrentUserProfileResult> handle(GetCurrentUserProfileQuery query) {
        Optional<UserProfileDetailOutboundResult> detailOptional = identityAdminOutboundPort.findCurrentUser();
        if (detailOptional.isEmpty()) {
            return Optional.empty();
        }
        UserProfileDetailOutboundResult userDetail = detailOptional.get();
        String merchantType = resolveMerchantType(query);
        return Optional.of(new CurrentUserProfileResult(userDetail, merchantType));
    }

    private String resolveMerchantType(GetCurrentUserProfileQuery query) {
        String scopeKey = query.scopeKey();
        String scopeId = query.scopeId();
        if (!MerchantScopeManifest.ACCOUNT_SCOPE_KEY.equals(scopeKey)
                || scopeId == null
                || scopeId.isBlank()) {
            return null;
        }
        try {
            Optional<MerchantOutboundResult> merchantResult = merchantOutboundPort.findMerchantById(
                    scopeId,
                    query.platformUserId()
            );
            return merchantResult == null || merchantResult.isEmpty()
                    ? null
                    : merchantResult.get().businessType();
        } catch (RuntimeException exception) {
            return null;
        }
    }

    @Override
    public Class<GetCurrentUserProfileQuery> getQueryType() {
        return GetCurrentUserProfileQuery.class;
    }
}
