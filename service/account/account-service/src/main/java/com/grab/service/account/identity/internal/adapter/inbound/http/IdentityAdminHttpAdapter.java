package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ChangeUserStatusHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GetUserProfileHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListUsersHttpMapper;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.grab.service.contract.http.account.identity.UserSummaryHttpResponse;
import com.identity.application.model.read.GetUserProfileQuery;
import com.identity.application.model.read.GetUserProfileResult;
import com.identity.application.model.read.ListUsersQuery;
import com.identity.application.model.read.ListUsersResult;
import com.identity.application.model.write.ChangeUserStatusCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/identity/users")
public class IdentityAdminHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final GetUserProfileHttpMapper getUserProfileMapper;
    private final ListUsersHttpMapper listUsersMapper;
    private final ChangeUserStatusHttpMapper changeUserStatusMapper;

    public IdentityAdminHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            GetUserProfileHttpMapper getUserProfileMapper,
            ListUsersHttpMapper listUsersMapper,
            ChangeUserStatusHttpMapper changeUserStatusMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.getUserProfileMapper = getUserProfileMapper;
        this.listUsersMapper = listUsersMapper;
        this.changeUserStatusMapper = changeUserStatusMapper;
    }

    @GetMapping("/{userId}")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<UserDetailHttpResponse> findUserById(@PathVariable String userId) {
        if (userId == null || userId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetUserProfileQuery query = getUserProfileMapper.toQuery(userId);
        try {
            GetUserProfileResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getUserProfileMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<List<UserSummaryHttpResponse>> listUsers(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ListUsersQuery query = listUsersMapper.toQuery(page, size);
        Page<ListUsersResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.map(listUsersMapper::toResponse).toList());
    }

    @PutMapping("/{userId}/status")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<Void> changeUserStatus(
            @PathVariable String userId,
            @RequestParam String status) {
        ChangeUserStatusCommand command = changeUserStatusMapper.toCommand(userId, status);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }
}
