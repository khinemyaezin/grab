package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.SellerSessionIdentityMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.CurrentUserProfileResult;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Service
public class SellerProfileQueryService {

    private final QueryBus queryBus;
    private final SellerSessionIdentityMapper mapper;

    public SellerProfileQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            SellerSessionIdentityMapper mapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus is required");
        this.mapper = Objects.requireNonNull(mapper, "mapper is required");
    }

    public Optional<CurrentUserProfileResponse> getProfile(SellerSecurityPrincipal principal) {
        if (principal == null) {
            return Optional.empty();
        }
        Optional<AccessContext> contextOptional = principal.getAccessContext();
        String scopeKey = contextOptional.map(AccessContext::scopeKey).orElse(null);
        String scopeId = contextOptional.map(AccessContext::scopeId).orElse(null);
        GetCurrentUserProfileQuery query = new GetCurrentUserProfileQuery(
                scopeKey,
                scopeId,
                principal.getPlatformUserId()
        );
        Optional<CurrentUserProfileResult> resultOptional = queryBus.dispatch(query);
        if (resultOptional == null || resultOptional.isEmpty()) {
            return Optional.empty();
        }
        CurrentUserProfileResult result = resultOptional.get();
        UserProfileDetailOutboundResult detail = result.userDetail();
        List<CurrentUserProfileResponse.AccessContextInfo> contexts =
                detail.accessContexts() == null
                        ? List.of()
                        : mapper.toProfileContextInfoList(detail.accessContexts());
        AuthenticatedActor actor = principal.actor();
        List<String> roles = actor.roles().stream().sorted().toList();
        List<String> permissions = actor.authorities().stream().sorted().toList();
        String primaryRole = roles.isEmpty() ? "" : roles.getFirst();
        CurrentUserProfileResponse.AccessContextInfo currentContext = contextOptional
                .map(ac -> new CurrentUserProfileResponse.AccessContextInfo(
                        ac.assignmentId(),
                        primaryRole,
                        ac.scopeKey(),
                        ac.scopeId(),
                        "ACTIVE"
                ))
                .orElse(null);

        CurrentUserProfileResponse response = new CurrentUserProfileResponse(
                detail.id(),
                detail.email(),
                detail.status(),
                detail.createdAt(),
                roles,
                permissions,
                result.merchantType(),
                contexts,
                currentContext
        );
        return Optional.of(response);
    }
}
