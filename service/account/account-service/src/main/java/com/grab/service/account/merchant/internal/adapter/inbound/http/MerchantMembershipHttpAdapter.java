package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.AcceptMerchantMemberInvitationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeMerchantMemberRoleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.InviteMerchantMemberHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantMembersHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.RemoveMerchantMemberHttpMapper;
import com.grab.service.contract.http.account.merchant.InviteMemberHttpRequest;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.read.ListMerchantMembersQuery;
import com.merchant.application.model.write.AcceptMerchantMemberInvitationCommand;
import com.merchant.application.model.write.ChangeMerchantMemberRoleCommand;
import com.merchant.application.model.write.InviteMerchantMemberCommand;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.model.write.RemoveMerchantMemberCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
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
@RequestMapping("/internal/v1/merchants/{merchantId}/members")
public class MerchantMembershipHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final InviteMerchantMemberHttpMapper inviteMemberMapper;
    private final AcceptMerchantMemberInvitationHttpMapper acceptInvitationMapper;
    private final ChangeMerchantMemberRoleHttpMapper changeRoleMapper;
    private final RemoveMerchantMemberHttpMapper removeMemberMapper;
    private final ListMerchantMembersHttpMapper listMembersMapper;

    public MerchantMembershipHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            InviteMerchantMemberHttpMapper inviteMemberMapper,
            AcceptMerchantMemberInvitationHttpMapper acceptInvitationMapper,
            ChangeMerchantMemberRoleHttpMapper changeRoleMapper,
            RemoveMerchantMemberHttpMapper removeMemberMapper,
            ListMerchantMembersHttpMapper listMembersMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.inviteMemberMapper = inviteMemberMapper;
        this.acceptInvitationMapper = acceptInvitationMapper;
        this.changeRoleMapper = changeRoleMapper;
        this.removeMemberMapper = removeMemberMapper;
        this.listMembersMapper = listMembersMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<MemberHttpResponse> inviteMember(
            @PathVariable String merchantId,
            @RequestBody InviteMemberHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String authenticatedUserId = actor.platformUserId();
        AccessContext accessContext = actor.accessContext();
        String scopeKey = accessContext != null && accessContext.scopeKey() != null && !accessContext.scopeKey().isBlank()
                ? accessContext.scopeKey()
                : request.scopeKey();
        String scopeId = accessContext != null && accessContext.scopeId() != null && !accessContext.scopeId().isBlank()
                ? accessContext.scopeId()
                : request.scopeId();
        InviteMemberHttpRequest normalized = new InviteMemberHttpRequest(
                merchantId,
                authenticatedUserId,
                request.targetUserId(),
                request.targetEmail(),
                request.role(),
                request.expiresAt(),
                scopeKey,
                scopeId
        );
        InviteMerchantMemberCommand command = inviteMemberMapper.toCommand(normalized, actor.roles());
        MerchantMemberResult result = commandBus.dispatch(command);
        MemberHttpResponse response = inviteMemberMapper.toResponse(result);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{memberId}/accept")
    public ResponseEntity<MemberHttpResponse> acceptInvitation(
            @PathVariable String merchantId,
            @PathVariable String memberId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String authenticatedUserId = actor.platformUserId();
        String authenticatedEmail = actor.email();
        AcceptMerchantMemberInvitationCommand command = acceptInvitationMapper.toCommand(
                merchantId, memberId, authenticatedUserId, authenticatedEmail
        );
        MerchantMemberResult result = commandBus.dispatch(command);
        MemberHttpResponse response = acceptInvitationMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{memberId}/role")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<MemberHttpResponse> updateMemberRole(
            @PathVariable String merchantId,
            @PathVariable String memberId,
            @RequestParam(required = false) String actorId,
            @RequestParam String newRole,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String authenticatedUserId = actor.platformUserId();
        ChangeMerchantMemberRoleCommand command = changeRoleMapper.toCommand(
                merchantId, memberId, authenticatedUserId, newRole);
        MerchantMemberResult result = commandBus.dispatch(command);
        MemberHttpResponse response = changeRoleMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{memberId}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<MemberHttpResponse> removeMember(
            @PathVariable String merchantId,
            @PathVariable String memberId,
            @RequestParam(required = false) String actorId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String authenticatedUserId = actor.platformUserId();
        RemoveMerchantMemberCommand command = removeMemberMapper.toCommand(
                merchantId, memberId, authenticatedUserId, actor.roles());
        MerchantMemberResult result = commandBus.dispatch(command);
        MemberHttpResponse response = removeMemberMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @GetMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<List<MemberHttpResponse>> listMembers(@PathVariable String merchantId) {
        ListMerchantMembersQuery query = listMembersMapper.toQuery(merchantId);
        List<MerchantMemberResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<MemberHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<MemberHttpResponse> responses = results.stream()
                .map(listMembersMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }
}
