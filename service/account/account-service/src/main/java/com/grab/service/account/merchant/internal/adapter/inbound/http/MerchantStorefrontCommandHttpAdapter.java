package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeStorefrontLifecycleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.CreateStorefrontHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.CreateStorefrontMediaUploadHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateStorefrontProfileHttpMapper;
import com.grab.service.account.merchant.internal.security.StorefrontScopeTargetResolver;
import com.grab.service.contract.http.account.merchant.CreateStorefrontHttpRequest;
import com.grab.service.contract.http.account.merchant.CreateStorefrontMediaUploadHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontHttpResponse;
import com.grab.service.contract.http.account.merchant.StorefrontLifecycleHttpRequest;
import com.grab.service.contract.http.account.merchant.StorefrontMediaUploadHttpResponse;
import com.grab.service.contract.http.account.merchant.UpdateStorefrontHttpRequest;
import com.merchant.application.model.write.ChangeStorefrontLifecycleCommand;
import com.merchant.application.model.write.StorefrontResult;
import com.merchant.application.security.MerchantScopeManifest;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/merchants/{merchantId}/storefronts")
public class MerchantStorefrontCommandHttpAdapter {

    private final CommandBus commandBus;
    private final CreateStorefrontHttpMapper createStorefrontMapper;
    private final UpdateStorefrontProfileHttpMapper updateProfileMapper;
    private final CreateStorefrontMediaUploadHttpMapper mediaUploadMapper;
    private final ChangeStorefrontLifecycleHttpMapper lifecycleMapper;

    public MerchantStorefrontCommandHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            CreateStorefrontHttpMapper createStorefrontMapper,
            UpdateStorefrontProfileHttpMapper updateProfileMapper,
            CreateStorefrontMediaUploadHttpMapper mediaUploadMapper,
            ChangeStorefrontLifecycleHttpMapper lifecycleMapper
    ) {
        this.commandBus = commandBus;
        this.createStorefrontMapper = createStorefrontMapper;
        this.updateProfileMapper = updateProfileMapper;
        this.mediaUploadMapper = mediaUploadMapper;
        this.lifecycleMapper = lifecycleMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<StorefrontHttpResponse> createStorefront(
            @PathVariable String merchantId,
            @RequestBody CreateStorefrontHttpRequest request
    ) {
        CreateStorefrontHttpRequest normalized = new CreateStorefrontHttpRequest(
                merchantId, request.name(), request.slug());
        StorefrontResult result = commandBus.dispatch(createStorefrontMapper.toCommand(normalized));
        return ResponseEntity.status(HttpStatus.CREATED).body(createStorefrontMapper.toResponse(result));
    }

    @PatchMapping("/{storefrontId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> updateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @RequestBody UpdateStorefrontHttpRequest request
    ) {
        StorefrontResult result = commandBus.dispatch(updateProfileMapper.toCommand(storefrontId, merchantId, request));
        return ResponseEntity.ok(updateProfileMapper.toResponse(result));
    }

    @PostMapping("/{storefrontId}/media/uploads")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontMediaUploadHttpResponse> createMediaUpload(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @RequestBody CreateStorefrontMediaUploadHttpRequest request
    ) {
        return ResponseEntity.ok(mediaUploadMapper.toResponse(
                commandBus.dispatch(mediaUploadMapper.toCommand(merchantId, storefrontId, request))));
    }

    @PostMapping("/{storefrontId}/activate")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> activateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId
    ) {
        return transition(merchantId, storefrontId, ChangeStorefrontLifecycleCommand.Action.ACTIVATE, null);
    }

    @PostMapping("/{storefrontId}/suspend")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> suspendStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @RequestBody(required = false) StorefrontLifecycleHttpRequest request
    ) {
        String reason = request == null ? null : request.reason();
        return transition(merchantId, storefrontId, ChangeStorefrontLifecycleCommand.Action.SUSPEND, reason);
    }

    @PostMapping("/{storefrontId}/reactivate")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> reactivateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId
    ) {
        return transition(merchantId, storefrontId, ChangeStorefrontLifecycleCommand.Action.REACTIVATE, null);
    }

    @PostMapping("/{storefrontId}/close")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.STOREFRONT_SCOPE_KEY,
            resourceType = StorefrontScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "storefrontId"
    )
    public ResponseEntity<StorefrontHttpResponse> closeStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @RequestBody(required = false) StorefrontLifecycleHttpRequest request
    ) {
        String reason = request == null ? null : request.reason();
        return transition(merchantId, storefrontId, ChangeStorefrontLifecycleCommand.Action.CLOSE, reason);
    }

    private ResponseEntity<StorefrontHttpResponse> transition(
            String merchantId,
            String storefrontId,
            ChangeStorefrontLifecycleCommand.Action action,
            String reason
    ) {
        StorefrontResult result = commandBus.dispatch(
                lifecycleMapper.toCommand(storefrontId, merchantId, action, reason));
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }
}
