package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.GetCurrentUserProfileMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.CurrentUserProfileResult;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Objects;
import java.util.Optional;

@Service
public class SellerProfileQueryService {

    private final QueryBus queryBus;
    private final GetCurrentUserProfileMapper mapper;

    public SellerProfileQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            GetCurrentUserProfileMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
    }

    public Optional<CurrentUserProfileResponse> getProfile(SellerSecurityPrincipal principal) {
        if (principal == null) {
            return Optional.empty();
        }
        GetCurrentUserProfileQuery query = mapper.toQuery(principal);
        Optional<CurrentUserProfileResult> resultOptional = queryBus.dispatch(query);
        if (resultOptional == null || resultOptional.isEmpty()) {
            return Optional.empty();
        }
        CurrentUserProfileResult result = resultOptional.get();
        CurrentUserProfileResponse response = mapper.toResponse(result, principal);
        return Optional.of(response);
    }
}
