package com.identity.application.service;

import com.identity.application.model.read.FindUsersByIdsQuery;
import com.identity.application.model.read.IdentityUserSummary;
import com.identity.application.port.inbound.FindUsersByIdsUseCase;
import com.identity.application.port.outbound.UserQueryPort;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Set;

@RequiredArgsConstructor
public class FindUsersByIdsService implements FindUsersByIdsUseCase {

    private final UserQueryPort userQueryPort;

    @Override
    public Map<String, IdentityUserSummary> execute(FindUsersByIdsQuery query) {
        if (query == null || query.userIds() == null || query.userIds().isEmpty()) {
            return Map.of();
        }
        Set<String> userIds = query.userIds();
        return userQueryPort.findByUserIds(userIds);
    }
}
