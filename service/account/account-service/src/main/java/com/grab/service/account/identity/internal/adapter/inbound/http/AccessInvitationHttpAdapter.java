package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.AcceptAccessInvitationHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.CancelAccessInvitationHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.CreateAccessInvitationHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.DeclineAccessInvitationHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListPendingAccessInvitationsByEmailHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListPendingAccessInvitationsByScopeHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ResendAccessInvitationHttpMapper;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.grab.service.contract.http.account.identity.AcceptAccessInvitationHttpRequest;
import com.grab.service.contract.http.account.identity.AccessAssignmentHttpResponse;
import com.grab.service.contract.http.account.identity.AccessInvitationHttpResponse;
import com.grab.service.contract.http.account.identity.CreateAccessInvitationHttpRequest;
import com.identity.application.model.read.ListPendingAccessInvitationsByEmailQuery;
import com.identity.application.model.read.ListPendingAccessInvitationsByScopeQuery;
import com.identity.application.model.write.AcceptAccessInvitationCommand;
import com.identity.application.model.write.AccessAssignmentResult;
import com.identity.application.model.write.AccessInvitationResult;
import com.identity.application.model.write.CancelAccessInvitationCommand;
import com.identity.application.model.write.CreateAccessInvitationCommand;
import com.identity.application.model.write.DeclineAccessInvitationCommand;
import com.identity.application.model.write.ResendAccessInvitationCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/internal/v1/identity/invitations")
public class AccessInvitationHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final CreateAccessInvitationHttpMapper createInvitationMapper;
    private final AcceptAccessInvitationHttpMapper acceptInvitationMapper;
    private final CancelAccessInvitationHttpMapper cancelInvitationMapper;
    private final DeclineAccessInvitationHttpMapper declineInvitationMapper;
    private final ResendAccessInvitationHttpMapper resendInvitationMapper;
    private final ListPendingAccessInvitationsByEmailHttpMapper listByEmailMapper;
    private final ListPendingAccessInvitationsByScopeHttpMapper listByScopeMapper;

    public AccessInvitationHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            CreateAccessInvitationHttpMapper createInvitationMapper,
            AcceptAccessInvitationHttpMapper acceptInvitationMapper,
            CancelAccessInvitationHttpMapper cancelInvitationMapper,
            DeclineAccessInvitationHttpMapper declineInvitationMapper,
            ResendAccessInvitationHttpMapper resendInvitationMapper,
            ListPendingAccessInvitationsByEmailHttpMapper listByEmailMapper,
            ListPendingAccessInvitationsByScopeHttpMapper listByScopeMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.createInvitationMapper = createInvitationMapper;
        this.acceptInvitationMapper = acceptInvitationMapper;
        this.cancelInvitationMapper = cancelInvitationMapper;
        this.declineInvitationMapper = declineInvitationMapper;
        this.resendInvitationMapper = resendInvitationMapper;
        this.listByEmailMapper = listByEmailMapper;
        this.listByScopeMapper = listByScopeMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<AccessInvitationHttpResponse> createInvitation(
            @RequestBody CreateAccessInvitationHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        AccessContext context = actor.accessContext();
        String actorScopeKey = context == null ? null : context.scopeKey();
        String actorScopeId = context == null ? null : context.scopeId();
        Set<String> actorRoles = actor.roles();
        CreateAccessInvitationHttpRequest normalized = new CreateAccessInvitationHttpRequest(
                request.inviteeEmail(),
                request.roleCode(),
                request.scopeKey(),
                request.scopeId(),
                request.expiresAt(),
                actor.platformUserId(),
                actorScopeKey,
                actorScopeId,
                actorRoles
        );
        CreateAccessInvitationCommand command = createInvitationMapper.toCommand(normalized);
        AccessInvitationResult result = commandBus.dispatch(command);
        AccessInvitationHttpResponse response = createInvitationMapper.toResponse(result);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/accept")
    public ResponseEntity<AccessAssignmentHttpResponse> acceptInvitation(
            @RequestBody AcceptAccessInvitationHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        AcceptAccessInvitationCommand command = acceptInvitationMapper.toCommand(
                request,
                actor.platformUserId(),
                actor.email()
        );
        AccessAssignmentResult result = commandBus.dispatch(command);
        AccessAssignmentHttpResponse response = acceptInvitationMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{invitationId}")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<AccessInvitationHttpResponse> cancelInvitation(
            @PathVariable String invitationId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        AccessContext context = actor.accessContext();
        String actorScopeKey = context == null ? null : context.scopeKey();
        String actorScopeId = context == null ? null : context.scopeId();
        CancelAccessInvitationCommand command = cancelInvitationMapper.toCommand(
                invitationId,
                actorScopeKey,
                actorScopeId,
                actor.roles()
        );
        AccessInvitationResult result = commandBus.dispatch(command);
        AccessInvitationHttpResponse response = cancelInvitationMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{invitationId}/decline")
    public ResponseEntity<AccessInvitationHttpResponse> declineInvitation(
            @PathVariable String invitationId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String actorUserId = actor.platformUserId();
        String actorEmail = actor.email();
        DeclineAccessInvitationCommand command = declineInvitationMapper.toCommand(
                invitationId,
                actorUserId,
                actorEmail
        );
        AccessInvitationResult result = commandBus.dispatch(command);
        AccessInvitationHttpResponse response = declineInvitationMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{invitationId}/resend")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<AccessInvitationHttpResponse> resendInvitation(
            @PathVariable String invitationId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        AccessContext context = actor.accessContext();
        String actorScopeKey = context == null ? null : context.scopeKey();
        String actorScopeId = context == null ? null : context.scopeId();
        Set<String> actorRoles = actor.roles();
        ResendAccessInvitationCommand command = resendInvitationMapper.toCommand(
                invitationId,
                null,
                actorScopeKey,
                actorScopeId,
                actorRoles
        );
        AccessInvitationResult result = commandBus.dispatch(command);
        AccessInvitationHttpResponse response = resendInvitationMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/me")
    public ResponseEntity<List<AccessInvitationHttpResponse>> listMyPendingInvitations(
            @RequestParam(required = false) String scopeKey,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        ListPendingAccessInvitationsByEmailQuery query = listByEmailMapper.toQuery(actor.email(), scopeKey);
        List<AccessInvitationResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<AccessInvitationHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<AccessInvitationHttpResponse> responses = results.stream()
                .map(listByEmailMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<List<AccessInvitationHttpResponse>> listPendingByScope(
            @RequestParam String scopeKey,
            @RequestParam String scopeId) {
        ListPendingAccessInvitationsByScopeQuery query = listByScopeMapper.toQuery(scopeKey, scopeId);
        List<AccessInvitationResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<AccessInvitationHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<AccessInvitationHttpResponse> responses = results.stream()
                .map(listByScopeMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }
}
