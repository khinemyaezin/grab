package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.CreateMerchantRoleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListAssignableMerchantAuthoritiesHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantRolesHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.RemoveMerchantRoleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateMerchantRoleHttpMapper;
import com.grab.service.contract.http.account.identity.AssignableAuthorityHttpResponse;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.grab.service.contract.http.account.merchant.CreateMerchantRoleHttpRequest;
import com.grab.service.contract.http.account.merchant.UpdateMerchantRoleHttpRequest;
import com.merchant.application.model.read.AssignableMerchantAuthorityResult;
import com.merchant.application.model.read.ListAssignableMerchantAuthoritiesQuery;
import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.write.CreateMerchantRoleCommand;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.model.write.RemoveMerchantRoleCommand;
import com.merchant.application.model.write.UpdateMerchantRoleCommand;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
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
import java.util.Set;

@RestController
@RequestMapping("/internal/v1/merchants/{merchantId}/roles")
public class MerchantRoleHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final ListMerchantRolesHttpMapper listRolesMapper;
    private final ListAssignableMerchantAuthoritiesHttpMapper listAssignableAuthoritiesMapper;
    private final CreateMerchantRoleHttpMapper createRoleMapper;
    private final UpdateMerchantRoleHttpMapper updateRoleMapper;
    private final RemoveMerchantRoleHttpMapper removeRoleMapper;

    public MerchantRoleHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            ListMerchantRolesHttpMapper listRolesMapper,
            ListAssignableMerchantAuthoritiesHttpMapper listAssignableAuthoritiesMapper,
            CreateMerchantRoleHttpMapper createRoleMapper,
            UpdateMerchantRoleHttpMapper updateRoleMapper,
            RemoveMerchantRoleHttpMapper removeRoleMapper
    ) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.listRolesMapper = listRolesMapper;
        this.listAssignableAuthoritiesMapper = listAssignableAuthoritiesMapper;
        this.createRoleMapper = createRoleMapper;
        this.updateRoleMapper = updateRoleMapper;
        this.removeRoleMapper = removeRoleMapper;
    }

    @GetMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<RolePageHttpResponse> listRoles(
            @PathVariable String merchantId,
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) String kind,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean assignable,
            @RequestParam(required = false) String authorityCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String scopeKey,
            @RequestParam(required = false) String scopeId,
            @AuthenticationPrincipal AuthenticatedActor actor
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        String resolvedScopeKey = resolveScopeKey(actor, scopeKey);
        String resolvedScopeId = resolveScopeId(actor, scopeId);
        ListMerchantRolesQuery query = listRolesMapper.toQuery(
                merchantId, name, code, kind, active, assignable, authorityCode, pageable, resolvedScopeKey, resolvedScopeId
        );
        Page<MerchantRoleResult> roles = queryBus.dispatch(query);
        if (roles == null || roles.isEmpty()) {
            long totalElements = roles == null ? 0L : roles.getTotalElements();
            RolePageHttpResponse emptyPage = new RolePageHttpResponse(
                    Collections.emptyList(), safePage, safeSize, totalElements
            );
            return ResponseEntity.ok(emptyPage);
        }
        List<RoleItemHttpResponse> responses = roles.getContent().stream()
                .map(listRolesMapper::toResponse)
                .toList();
        RolePageHttpResponse pageResponse = new RolePageHttpResponse(
                responses, safePage, safeSize, roles.getTotalElements()
        );
        return ResponseEntity.ok(pageResponse);
    }

    @GetMapping("/assignable-authorities")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<List<AssignableAuthorityHttpResponse>> listAssignableAuthorities(
            @PathVariable String merchantId,
            @AuthenticationPrincipal AuthenticatedActor actor
    ) {
        Set<String> actorAuthorities = actor == null ? Set.of() : actor.authorities();
        ListAssignableMerchantAuthoritiesQuery query =
                listAssignableAuthoritiesMapper.toQuery(merchantId, actorAuthorities);
        List<AssignableMerchantAuthorityResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<AssignableAuthorityHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<AssignableAuthorityHttpResponse> responses = results.stream()
                .map(listAssignableAuthoritiesMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PostMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<RoleItemHttpResponse> createRole(
            @PathVariable String merchantId,
            @RequestBody CreateMerchantRoleHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor
    ) {
        Set<String> actorAuthorities = actor == null ? Set.of() : actor.authorities();
        String scopeKey = resolveScopeKey(actor, request == null ? null : request.scopeKey());
        String scopeId = resolveScopeId(actor, request == null ? null : request.scopeId());
        CreateMerchantRoleCommand command = createRoleMapper.toCommand(
                merchantId, request, actorAuthorities, scopeKey, scopeId
        );
        MerchantRoleResult result = commandBus.dispatch(command);
        RoleItemHttpResponse response = createRoleMapper.toResponse(result);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/{roleCode}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<RoleItemHttpResponse> updateRole(
            @PathVariable String merchantId,
            @PathVariable String roleCode,
            @RequestBody UpdateMerchantRoleHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor
    ) {
        Set<String> actorAuthorities = actor == null ? Set.of() : actor.authorities();
        String scopeKey = resolveScopeKey(actor, request == null ? null : request.scopeKey());
        String scopeId = resolveScopeId(actor, request == null ? null : request.scopeId());
        UpdateMerchantRoleCommand command = updateRoleMapper.toCommand(
                merchantId, roleCode, request, actorAuthorities, scopeKey, scopeId
        );
        MerchantRoleResult result = commandBus.dispatch(command);
        RoleItemHttpResponse response = updateRoleMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{roleCode}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<Void> removeRole(
            @PathVariable String merchantId,
            @PathVariable String roleCode,
            @RequestParam(required = false) String scopeKey,
            @RequestParam(required = false) String scopeId,
            @AuthenticationPrincipal AuthenticatedActor actor
    ) {
        String resolvedScopeKey = resolveScopeKey(actor, scopeKey);
        String resolvedScopeId = resolveScopeId(actor, scopeId);
        RemoveMerchantRoleCommand command = removeRoleMapper.toCommand(
                merchantId, roleCode, resolvedScopeKey, resolvedScopeId
        );
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    private static String resolveScopeKey(AuthenticatedActor actor, String fallback) {
        AccessContext accessContext = actor == null ? null : actor.accessContext();
        if (accessContext != null && accessContext.scopeKey() != null && !accessContext.scopeKey().isBlank()) {
            return accessContext.scopeKey();
        }
        return fallback;
    }

    private static String resolveScopeId(AuthenticatedActor actor, String fallback) {
        AccessContext accessContext = actor == null ? null : actor.accessContext();
        if (accessContext != null && accessContext.scopeId() != null && !accessContext.scopeId().isBlank()) {
            return accessContext.scopeId();
        }
        return fallback;
    }
}
