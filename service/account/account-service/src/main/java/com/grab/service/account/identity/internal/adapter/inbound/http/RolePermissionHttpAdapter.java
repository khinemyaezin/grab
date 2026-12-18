package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.CreateRoleHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListAssignableAuthoritiesHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListRolesHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ManageAuthorityHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.SearchRolesHttpMapper;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.grab.service.contract.http.account.identity.AssignableAuthorityHttpResponse;
import com.grab.service.contract.http.account.identity.CreateRoleHttpRequest;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.grab.service.contract.http.account.identity.RoleSuggestionHttpResponse;
import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.ListAuthoritiesByCodesQuery;
import com.identity.application.model.read.ListRolesQuery;
import com.identity.application.model.read.ListRolesResult;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.application.model.read.SearchRolesQuery;
import com.identity.application.model.read.SearchRolesResult;
import com.identity.application.model.write.CreateRoleCommand;
import com.identity.application.model.write.ManageAuthorityCommand;
import com.identity.application.model.write.RoleResult;
import com.identity.domain.enums.RoleKind;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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

@RestController
@RequestMapping("/internal/v1/identity/roles")
public class RolePermissionHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final CreateRoleHttpMapper createRoleMapper;
    private final ManageAuthorityHttpMapper manageAuthorityMapper;
    private final ListRolesHttpMapper listRolesMapper;
    private final SearchRolesHttpMapper searchRolesMapper;
    private final ListAssignableAuthoritiesHttpMapper listAssignableAuthoritiesMapper;

    public RolePermissionHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            CreateRoleHttpMapper createRoleMapper,
            ManageAuthorityHttpMapper manageAuthorityMapper,
            ListRolesHttpMapper listRolesMapper,
            SearchRolesHttpMapper searchRolesMapper,
            ListAssignableAuthoritiesHttpMapper listAssignableAuthoritiesMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.createRoleMapper = createRoleMapper;
        this.manageAuthorityMapper = manageAuthorityMapper;
        this.listRolesMapper = listRolesMapper;
        this.searchRolesMapper = searchRolesMapper;
        this.listAssignableAuthoritiesMapper = listAssignableAuthoritiesMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<RoleItemHttpResponse> createRole(@RequestBody CreateRoleHttpRequest request) {
        CreateRoleCommand command = createRoleMapper.toCommand(request);
        RoleResult result = commandBus.dispatch(command);
        RoleItemHttpResponse response = createRoleMapper.toResponse(result);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{roleCode}/authorities/{authorityCode}")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<Void> grantAuthorityToRole(
            @PathVariable String roleCode,
            @PathVariable String authorityCode) {
        ManageAuthorityCommand command = manageAuthorityMapper.toCommand(roleCode, authorityCode, true);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{roleCode}/authorities/{authorityCode}")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<Void> revokeAuthorityFromRole(
            @PathVariable String roleCode,
            @PathVariable String authorityCode) {
        ManageAuthorityCommand command = manageAuthorityMapper.toCommand(roleCode, authorityCode, false);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<RolePageHttpResponse> listRoles(
            @RequestParam(required = false) String name,
            @RequestParam(required = false) String code,
            @RequestParam(required = false) RoleKind kind,
            @RequestParam(required = false) Boolean active,
            @RequestParam(required = false) Boolean assignable,
            @RequestParam(required = false) String authorityCode,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        RoleSearchCriteria criteria = new RoleSearchCriteria(
                name,
                code,
                kind,
                active,
                assignable,
                authorityCode
        );
        ListRolesQuery query = listRolesMapper.toQuery(criteria, safePage, safeSize);
        Page<ListRolesResult> roles = queryBus.dispatch(query);
        if (roles == null || roles.isEmpty()) {
            long totalElements = roles == null ? 0L : roles.getTotalElements();
            return ResponseEntity.ok(new RolePageHttpResponse(Collections.emptyList(), safePage, safeSize, totalElements));
        }
        List<RoleItemHttpResponse> responses = roles.getContent().stream()
                .map(listRolesMapper::toResponse)
                .toList();
        return ResponseEntity.ok(new RolePageHttpResponse(responses, safePage, safeSize, roles.getTotalElements()));
    }

    @GetMapping("/search")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<List<RoleSuggestionHttpResponse>> searchRoles(
            @RequestParam(required = false) String name) {
        SearchRolesQuery searchQuery = searchRolesMapper.toQuery(name);
        SearchRolesResult results = queryBus.dispatch(searchQuery);
        if (results == null || results.roles() == null) {
            List<RoleSuggestionHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<RoleSuggestionHttpResponse> responses = results.roles().stream()
                .map(searchRolesMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/assignable-authorities")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY
    })
    public ResponseEntity<List<AssignableAuthorityHttpResponse>> listAssignableAuthorities() {
        ListAuthoritiesByCodesQuery query = listAssignableAuthoritiesMapper.toQuery();
        List<AssignableAuthorityView> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<AssignableAuthorityHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<AssignableAuthorityHttpResponse> responses = results.stream()
                .map(listAssignableAuthoritiesMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }
}
