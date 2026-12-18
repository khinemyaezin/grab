package com.grab.service.sellerbff.internal.query.model;

import com.grab.framework.cqrs.query.Query;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessAssignmentOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AccessContextOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AuthorityOptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RolePageOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleSearchOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.UserProfileDetailOutboundResult;

import java.util.List;
import java.util.Optional;

public final class SellerIdentityAdminQueries {

    private SellerIdentityAdminQueries() {}

    public record GetCurrentUserProfileQuery(
            String scopeKey,
            String scopeId,
            String platformUserId
    ) implements Query<Optional<CurrentUserProfileResult>> {
        public GetCurrentUserProfileQuery() {
            this(null, null, null);
        }
    }

    public record CurrentUserProfileResult(
            UserProfileDetailOutboundResult userDetail,
            String merchantType
    ) {}

    public record ListRolesQuery(
            String name,
            int page,
            int size
    ) implements Query<RolePageOutboundResult> {}

    public record SearchRolesQuery(
            String name
    ) implements Query<List<RoleSearchOutboundResult>> {}

    public record ListAccessAssignmentsForUserQuery(
            String userId,
            String actorScopeKey,
            String actorScopeId
    ) implements Query<List<AccessAssignmentOutboundResult>> {}

    public record ListCurrentUserAccessContextsQuery() implements Query<List<AccessContextOutboundResult>> {}

    public record ListAssignableMerchantAuthoritiesQuery() implements Query<List<AuthorityOptionOutboundResult>> {}
}
