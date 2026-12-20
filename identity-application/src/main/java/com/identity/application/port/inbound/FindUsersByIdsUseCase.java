package com.identity.application.port.inbound;

import com.identity.application.model.read.FindUsersByIdsQuery;
import com.identity.application.model.read.IdentityUserSummary;

import java.util.Map;

public interface FindUsersByIdsUseCase {
    Map<String, IdentityUserSummary> execute(FindUsersByIdsQuery query);
}
