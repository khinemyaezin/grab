package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.account.merchant.internal.security.StorefrontScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeStorefrontLifecycleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.CreateStorefrontHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetStorefrontHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListStorefrontsByMerchantHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateStorefrontProfileHttpMapper;
import com.grab.service.contract.http.account.merchant.CreateStorefrontHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.grab.service.contract.http.account.merchant.UpdateStorefrontHttpRequest;
import com.merchant.application.model.read.GetStorefrontQuery;
import com.merchant.application.model.read.ListStorefrontsByMerchantQuery;
import com.merchant.application.model.write.ChangeStorefrontLifecycleCommand;
import com.merchant.application.model.write.CreateStorefrontCommand;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.model.write.UpdateStorefrontProfileCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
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
@RequestMapping("/internal/v1/merchants/{merchantId}/storefronts")
public class MerchantStorefrontHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final CreateStorefrontHttpMapper createStorefrontMapper;
    private final UpdateStorefrontProfileHttpMapper updateProfileMapper;
    private final ChangeStorefrontLifecycleHttpMapper lifecycleMapper;
    private final GetStorefrontHttpMapper getStorefrontMapper;
    private final ListStorefrontsByMerchantHttpMapper listStorefrontsMapper;

    public MerchantStorefrontHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            CreateStorefrontHttpMapper createStorefrontMapper,
            UpdateStorefrontProfileHttpMapper updateProfileMapper,
            ChangeStorefrontLifecycleHttpMapper lifecycleMapper,
            GetStorefrontHttpMapper getStorefrontMapper,
            ListStorefrontsByMerchantHttpMapper listStorefrontsMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.createStorefrontMapper = createStorefrontMapper;
        this.updateProfileMapper = updateProfileMapper;
        this.lifecycleMapper = lifecycleMapper;
        this.getStorefrontMapper = getStorefrontMapper;
        this.listStorefrontsMapper = listStorefrontsMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<StorefrontHttpResponse> createStorefront(
            @PathVariable String merchantId,
            @RequestBody CreateStorefrontHttpRequest request) {
        CreateStorefrontHttpRequest normalized = new CreateStorefrontHttpRequest(
                merchantId, request.name(), request.slug()
        );
        CreateStorefrontCommand command = createStorefrontMapper.toCommand(normalized);
        StorefrontResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(createStorefrontMapper.toResponse(result));
    }

    @PutMapping("/{storefrontId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> updateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @RequestBody UpdateStorefrontHttpRequest request) {
        UpdateStorefrontProfileCommand command = updateProfileMapper.toCommand(storefrontId, merchantId, request);
        StorefrontResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(updateProfileMapper.toResponse(result));
    }

    @PostMapping("/{storefrontId}/activate")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<Void> activateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId) {
        ChangeStorefrontLifecycleCommand command = lifecycleMapper.toCommand(
                storefrontId, merchantId, ChangeStorefrontLifecycleCommand.Action.ACTIVATE, null
        );
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{storefrontId}/suspend")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<Void> suspendStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @RequestParam(required = false) String reason) {
        ChangeStorefrontLifecycleCommand command = lifecycleMapper.toCommand(
                storefrontId, merchantId, ChangeStorefrontLifecycleCommand.Action.SUSPEND, reason
        );
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{storefrontId}/reactivate")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<Void> reactivateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId) {
        ChangeStorefrontLifecycleCommand command = lifecycleMapper.toCommand(
                storefrontId, merchantId, ChangeStorefrontLifecycleCommand.Action.REACTIVATE, null
        );
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{storefrontId}/close")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<Void> closeStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId) {
        ChangeStorefrontLifecycleCommand command = lifecycleMapper.toCommand(
                storefrontId, merchantId, ChangeStorefrontLifecycleCommand.Action.CLOSE, null
        );
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{storefrontId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> findStorefrontById(
            @PathVariable String merchantId,
            @PathVariable String storefrontId) {
        GetStorefrontQuery query = getStorefrontMapper.toQuery(storefrontId, merchantId);
        try {
            StorefrontResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getStorefrontMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<List<StorefrontHttpResponse>> listStorefrontsByMerchant(@PathVariable String merchantId) {
        ListStorefrontsByMerchantQuery query = listStorefrontsMapper.toQuery(merchantId);
        List<StorefrontResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(listStorefrontsMapper::toResponse).toList());
    }
}
