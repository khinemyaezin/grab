package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ChangeAccessStatusHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GrantAccessHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListAccessAssignmentsHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ReplaceAccessHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.RevokeSessionsByScopeHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.SwitchAccessContextHttpMapper;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.grab.service.contract.http.account.identity.AssignAccessHttpRequest;
import com.grab.service.contract.http.account.identity.AuthTokensHttpResponse;
import com.grab.service.contract.http.account.identity.ChangeAssignmentStatusHttpRequest;
import com.grab.service.contract.http.account.identity.ReplaceAccessHttpRequest;
import com.grab.service.contract.http.account.identity.RevokeAccessHttpRequest;
import com.grab.service.contract.http.account.identity.RevokeSessionsByScopeHttpRequest;
import com.grab.service.contract.http.account.identity.SwitchContextHttpRequest;
import com.identity.application.model.read.ListAccessAssignmentsQuery;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.AuthResult;
import com.identity.application.model.write.ChangeAccessStatusCommand;
import com.identity.application.model.write.GrantAccessCommand;
import com.identity.application.model.write.ReplaceAccessCommand;
import com.identity.application.model.write.RevokeSessionsByScopeCommand;
import com.identity.application.model.write.SwitchAccessContextCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/identity/access")
public class AccessAssignmentHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final GrantAccessHttpMapper grantAccessMapper;
    private final ChangeAccessStatusHttpMapper changeAccessStatusMapper;
    private final ListAccessAssignmentsHttpMapper listAssignmentsMapper;
    private final ReplaceAccessHttpMapper replaceAccessMapper;
    private final RevokeSessionsByScopeHttpMapper revokeSessionsMapper;
    private final SwitchAccessContextHttpMapper switchContextMapper;

    public AccessAssignmentHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            GrantAccessHttpMapper grantAccessMapper,
            ChangeAccessStatusHttpMapper changeAccessStatusMapper,
            ListAccessAssignmentsHttpMapper listAssignmentsMapper,
            ReplaceAccessHttpMapper replaceAccessMapper,
            RevokeSessionsByScopeHttpMapper revokeSessionsMapper,
            SwitchAccessContextHttpMapper switchContextMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.grantAccessMapper = grantAccessMapper;
        this.changeAccessStatusMapper = changeAccessStatusMapper;
        this.listAssignmentsMapper = listAssignmentsMapper;
        this.replaceAccessMapper = replaceAccessMapper;
        this.revokeSessionsMapper = revokeSessionsMapper;
        this.switchContextMapper = switchContextMapper;
    }

    @PostMapping("/assignments")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<AccessAssignmentHttpResponse> assignAccess(@RequestBody AssignAccessHttpRequest request) {
        GrantAccessCommand command = grantAccessMapper.toCommand(request);
        AccessAssignmentResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(grantAccessMapper.toResponse(result));
    }

    @PutMapping("/assignments/{assignmentId}/status")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<AccessAssignmentHttpResponse> changeAssignmentStatus(
            @PathVariable String assignmentId,
            @RequestBody ChangeAssignmentStatusHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        AccessContext context = actor.accessContext();
        String actorScopeKey = context == null ? null : context.scopeKey();
        String actorScopeId = context == null ? null : context.scopeId();
        ChangeAssignmentStatusHttpRequest normalized = new ChangeAssignmentStatusHttpRequest(
                assignmentId,
                request.requestedStatus(),
                actorScopeKey,
                actorScopeId,
                actor.platformUserId(),
                actor.roles()
        );
        ChangeAccessStatusCommand command = changeAccessStatusMapper.toCommand(normalized);
        AccessAssignmentResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(changeAccessStatusMapper.toResponse(result));
    }

    @GetMapping("/users/{userId}/assignments")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<List<AccessAssignmentHttpResponse>> listAssignmentsForUser(
            @PathVariable String userId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        AccessContext context = actor.accessContext();
        String actorScopeKey = context == null ? null : context.scopeKey();
        String actorScopeId = context == null ? null : context.scopeId();
        ListAccessAssignmentsQuery query = listAssignmentsMapper.toQuery(userId, actorScopeKey, actorScopeId);
        List<AccessAssignmentResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(listAssignmentsMapper::toResponse).toList());
    }

    @PostMapping("/replace")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<Void> replaceAccess(@RequestBody ReplaceAccessHttpRequest request) {
        ReplaceAccessCommand command = replaceAccessMapper.toCommand(request);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/revoke")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<Void> revokeAccess(@RequestBody RevokeAccessHttpRequest request) {
        ReplaceAccessCommand command = replaceAccessMapper.toRevokeCommand(request);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/revoke-sessions")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<Void> revokeSessionsByScope(@RequestBody RevokeSessionsByScopeHttpRequest request) {
        RevokeSessionsByScopeCommand command = revokeSessionsMapper.toCommand(request);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/switch-context")
    public ResponseEntity<AuthTokensHttpResponse> switchAccessContext(@RequestBody SwitchContextHttpRequest request) {
        SwitchAccessContextCommand command = switchContextMapper.toCommand(request);
        AuthResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(switchContextMapper.toResponse(result));
    }
}
