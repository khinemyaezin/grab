package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.grab.service.contract.http.account.scim.ScimAccessContext;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.grab.service.contract.http.account.scim.ScimEmail;
import com.grab.service.contract.http.account.scim.ScimName;
import com.grab.service.contract.http.account.scim.ScimUser;
import com.grab.service.contract.http.account.identity.UpdateScimStatusHttpRequest;
import com.identity.application.model.read.ExternalUserView;
import com.identity.application.model.read.GetExternalUserQuery;
import com.identity.application.model.read.GetUserAccessContextsQuery;
import com.identity.application.model.read.UserAccessContextsResult;
import com.identity.application.model.write.ExternalUserProvisionResult;
import com.identity.application.model.write.ProvisionExternalUserCommand;
import com.identity.application.model.write.UpdateExternalUserStatusCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/internal/v1/identity/scim/users")
public class ScimUserHttpAdapter {

    private final QueryBus queryBus;
    private final CommandBus commandBus;

    public ScimUserHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            @Qualifier("accountCommandBus") CommandBus commandBus) {
        this.queryBus = queryBus;
        this.commandBus = commandBus;
    }

    @PostMapping
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimUser> provisionUser(@RequestBody ScimUser request) {
        String email = request.userName();
        if ((email == null || email.isBlank()) && request.emails() != null && !request.emails().isEmpty()) {
            email = request.emails().getFirst().value();
        }
        String givenName = request.name() != null ? request.name().givenName() : null;
        String familyName = request.name() != null ? request.name().familyName() : null;

        ProvisionExternalUserCommand command = new ProvisionExternalUserCommand(
                request.externalId(), email, givenName, familyName);
        ExternalUserProvisionResult result = commandBus.dispatch(command);

        return ResponseEntity.ok(new ScimUser(
                List.of(ScimUser.SCHEMA_URI),
                result.userId().getValue(),
                result.externalId(),
                result.email(),
                new ScimName(givenName, familyName),
                List.of(new ScimEmail(result.email(), "work", true)),
                "ACTIVE".equalsIgnoreCase(result.status()),
                null
        ));
    }

    @GetMapping("/by-identifier/{idOrExternalId}")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimUser> getUser(@PathVariable String idOrExternalId) {
        if (idOrExternalId == null || idOrExternalId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        ExternalUserView userView = queryBus.dispatch(new GetExternalUserQuery(idOrExternalId));
        if (userView == null) {
            return ResponseEntity.notFound().build();
        }
        ScimAccessContextExtension extension = resolveContexts(userView);
        return ResponseEntity.ok(new ScimUser(
                List.of(ScimUser.SCHEMA_URI, ScimAccessContextExtension.SCHEMA_URI),
                userView.userId().getValue(),
                userView.externalId(),
                userView.email(),
                new ScimName(null, null),
                List.of(new ScimEmail(userView.email(), "work", true)),
                "ACTIVE".equalsIgnoreCase(userView.status()),
                extension
        ));
    }

    @PatchMapping("/by-identifier/{idOrExternalId}/status")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimUser> updateUserStatus(
            @PathVariable String idOrExternalId,
            @RequestBody UpdateScimStatusHttpRequest request) {
        UpdateExternalUserStatusCommand command = new UpdateExternalUserStatusCommand(idOrExternalId, request.active());
        ExternalUserProvisionResult result = commandBus.dispatch(command);

        return ResponseEntity.ok(new ScimUser(
                List.of(ScimUser.SCHEMA_URI),
                result.userId().getValue(),
                result.externalId(),
                result.email(),
                new ScimName(null, null),
                List.of(new ScimEmail(result.email(), "work", true)),
                "ACTIVE".equalsIgnoreCase(result.status()),
                null
        ));
    }

    @GetMapping("/by-identifier/{idOrExternalId}/access-contexts")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimAccessContextExtension> getUserAccessContexts(@PathVariable String idOrExternalId) {
        if (idOrExternalId == null || idOrExternalId.isBlank()) {
            return ResponseEntity.ok(new ScimAccessContextExtension(List.of()));
        }
        ExternalUserView userView = queryBus.dispatch(new GetExternalUserQuery(idOrExternalId));
        if (userView == null) {
            return ResponseEntity.ok(new ScimAccessContextExtension(List.of()));
        }
        return ResponseEntity.ok(resolveContexts(userView));
    }

    private ScimAccessContextExtension resolveContexts(ExternalUserView userView) {
        UserAccessContextsResult contextsResult = queryBus.dispatch(new GetUserAccessContextsQuery(userView.userId()));
        List<ScimAccessContext> contexts = contextsResult != null && contextsResult.contexts() != null
                ? contextsResult.contexts().stream()
                .map(c -> new ScimAccessContext(c.assignmentId(), c.scopeKey(), c.scopeId(), c.role(), c.displayName(), c.authorities()))
                .toList()
                : List.of();
        return new ScimAccessContextExtension(contexts);
    }
}
