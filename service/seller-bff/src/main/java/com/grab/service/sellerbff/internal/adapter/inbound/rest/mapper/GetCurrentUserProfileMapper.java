package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.CurrentUserProfileResult;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.GetCurrentUserProfileQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;
import java.util.Optional;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCurrentUserProfileMapper {

    public GetCurrentUserProfileQuery toQuery(SellerSecurityPrincipal principal) {
        Optional<AccessContext> contextOptional = principal.getAccessContext();
        String scopeKey = contextOptional.map(AccessContext::scopeKey).orElse(null);
        String scopeId = contextOptional.map(AccessContext::scopeId).orElse(null);
        return new GetCurrentUserProfileQuery(scopeKey, scopeId, principal.getPlatformUserId());
    }

    public abstract List<CurrentUserProfileResponse.AccessContextInfo> toContextInfoList(
            List<UserProfileDetailOutboundResult.AccessContextInfoOutboundResult> results
    );

    public CurrentUserProfileResponse toResponse(
            CurrentUserProfileResult result,
            SellerSecurityPrincipal principal
    ) {
        UserProfileDetailOutboundResult detail = result.userDetail();
        List<CurrentUserProfileResponse.AccessContextInfo> contexts =
                detail.accessContexts() == null ? List.of() : toContextInfoList(detail.accessContexts());
        AuthenticatedActor actor = principal.actor();
        List<String> roles = actor.roles().stream().sorted().toList();
        List<String> permissions = actor.authorities().stream().sorted().toList();
        String primaryRole = roles.isEmpty() ? "" : roles.getFirst();
        CurrentUserProfileResponse.AccessContextInfo currentContext = principal.getAccessContext()
                .map(ac -> new CurrentUserProfileResponse.AccessContextInfo(
                        ac.assignmentId(),
                        primaryRole,
                        ac.scopeKey(),
                        ac.scopeId(),
                        "ACTIVE"
                ))
                .orElse(null);
        return new CurrentUserProfileResponse(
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
    }
}
