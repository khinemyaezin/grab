package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GetExternalUserHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GetUserAccessContextsHttpMapper;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.grab.service.contract.http.account.scim.ScimUser;
import com.identity.application.model.read.ExternalUserView;
import com.identity.application.model.read.GetExternalUserQuery;
import com.identity.application.model.read.GetUserAccessContextsQuery;
import com.identity.application.model.read.UserAccessContextsResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/v1/identity/scim/users")
public class ScimUserQueryHttpAdapter {

    private final QueryBus queryBus;
    private final GetExternalUserHttpMapper getUserMapper;
    private final GetUserAccessContextsHttpMapper getContextsMapper;

    public ScimUserQueryHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            GetExternalUserHttpMapper getUserMapper,
            GetUserAccessContextsHttpMapper getContextsMapper
    ) {
        this.queryBus = queryBus;
        this.getUserMapper = getUserMapper;
        this.getContextsMapper = getContextsMapper;
    }

    @GetMapping("/by-identifier/{idOrExternalId}")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimUser> getUser(@PathVariable String idOrExternalId) {
        if (idOrExternalId == null || idOrExternalId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetExternalUserQuery userQuery = getUserMapper.toQuery(idOrExternalId);
        ExternalUserView userView = queryBus.dispatch(userQuery);
        if (userView == null) {
            return ResponseEntity.notFound().build();
        }
        ScimAccessContextExtension extension = resolveContexts(userView);
        ScimUser response = getUserMapper.toResponse(userView, extension);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/by-identifier/{idOrExternalId}/access-contexts")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimAccessContextExtension> getUserAccessContexts(@PathVariable String idOrExternalId) {
        if (idOrExternalId == null || idOrExternalId.isBlank()) {
            ScimAccessContextExtension empty = new ScimAccessContextExtension(List.of());
            return ResponseEntity.ok(empty);
        }
        GetExternalUserQuery userQuery = getUserMapper.toQuery(idOrExternalId);
        ExternalUserView userView = queryBus.dispatch(userQuery);
        if (userView == null) {
            ScimAccessContextExtension empty = new ScimAccessContextExtension(List.of());
            return ResponseEntity.ok(empty);
        }
        ScimAccessContextExtension extension = resolveContexts(userView);
        return ResponseEntity.ok(extension);
    }

    private ScimAccessContextExtension resolveContexts(ExternalUserView userView) {
        GetUserAccessContextsQuery contextsQuery = getContextsMapper.toQuery(userView.userId());
        UserAccessContextsResult contextsResult = queryBus.dispatch(contextsQuery);
        return getContextsMapper.toResponse(contextsResult);
    }
}
