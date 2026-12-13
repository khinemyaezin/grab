package com.grab.service.sellerbff.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UserProfileDetailResponse;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class GetCurrentUserProfileQueryHandler
        implements QueryHandler<GetCurrentUserProfileQuery, Optional<UserProfileDetailResponse>> {

    private final SellerIdentityAdminOutboundPort outboundPort;

    public GetCurrentUserProfileQueryHandler(SellerIdentityAdminOutboundPort outboundPort) {
        this.outboundPort = outboundPort;
    }

    @Override
    public Optional<UserProfileDetailResponse> handle(GetCurrentUserProfileQuery query) {
        return outboundPort.findCurrentUser();
    }

    @Override
    public Class<GetCurrentUserProfileQuery> getQueryType() {
        return GetCurrentUserProfileQuery.class;
    }
}
