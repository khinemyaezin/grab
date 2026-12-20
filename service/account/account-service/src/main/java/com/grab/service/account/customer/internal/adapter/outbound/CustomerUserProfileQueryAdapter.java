package com.grab.service.account.customer.internal.adapter.outbound;

import com.customer.application.port.outbound.UserProfileQueryPort;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.id.Id;
import com.grab.service.account.customer.internal.config.CustomerTransactional;
import com.identity.application.model.read.GetUserProfileQuery;
import com.identity.application.model.read.GetUserProfileResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;

import java.util.Collections;
import java.util.List;

@Component
public class CustomerUserProfileQueryAdapter implements UserProfileQueryPort {

    private final QueryBus queryBus;

    public CustomerUserProfileQueryAdapter(@Qualifier("accountQueryBus") QueryBus queryBus) {
        this.queryBus = queryBus;
    }

    @CustomerTransactional(propagation = Propagation.NOT_SUPPORTED)
    @Override
    public UserProfileResponse getUserProfile(Id userId) {
        if (userId == null) {
            return null;
        }
        GetUserProfileResult profile = queryBus.dispatch(new GetUserProfileQuery(userId));
        if (profile == null) {
            return null;
        }
        List<String> roles = profile.accessContexts() != null
                ? profile.accessContexts().stream()
                .map(GetUserProfileResult.AccessContextInfo::roleCode)
                .toList()
                : Collections.emptyList();
        return new UserProfileResponse(
                profile.id(),
                profile.email(),
                profile.status(),
                profile.createdAt(),
                roles
        );
    }
}
