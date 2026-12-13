package com.grab.service.merchandising.catalog.internal.adapter.inbound.http;

import com.catalog.application.model.write.CreateProductMediaUploadCommand;
import com.catalog.application.model.write.CreateStagedMediaUploadCommand;
import com.catalog.application.model.write.ProductMediaResult;
import com.catalog.application.model.write.ProductMediaUploadResult;
import com.catalog.application.model.write.ReplaceProductMediaCommand;
import com.catalog.application.model.write.SetVariantMediaCommand;
import com.catalog.application.model.write.SetVariantMediaResult;
import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.catalog.CreateProductMediaUploadHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.CreateStagedMediaUploadHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ProductMediaHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductMediaUploadHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ReplaceProductMediaHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.SetVariantMediaHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.SetVariantMediaHttpResponse;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.CreateProductMediaUploadHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.CreateStagedMediaUploadHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.ReplaceProductMediaHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.SetVariantMediaHttpMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/catalog/media")
public class CatalogMediaHttpAdapter {

    private final CommandBus commandBus;
    private final CreateStagedMediaUploadHttpMapper createStagedMediaUploadMapper;
    private final CreateProductMediaUploadHttpMapper createProductMediaUploadMapper;
    private final ReplaceProductMediaHttpMapper replaceProductMediaMapper;
    private final SetVariantMediaHttpMapper setVariantMediaMapper;

    public CatalogMediaHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            CreateStagedMediaUploadHttpMapper createStagedMediaUploadMapper,
            CreateProductMediaUploadHttpMapper createProductMediaUploadMapper,
            ReplaceProductMediaHttpMapper replaceProductMediaMapper,
            SetVariantMediaHttpMapper setVariantMediaMapper
    ) {
        this.commandBus = commandBus;
        this.createStagedMediaUploadMapper = createStagedMediaUploadMapper;
        this.createProductMediaUploadMapper = createProductMediaUploadMapper;
        this.replaceProductMediaMapper = replaceProductMediaMapper;
        this.setVariantMediaMapper = setVariantMediaMapper;
    }

    @PostMapping("/staged-uploads")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "request.merchantId")
    public ResponseEntity<ProductMediaUploadHttpResponse> createStagedMediaUpload(
            @RequestBody CreateStagedMediaUploadHttpRequest request
    ) {
        CreateStagedMediaUploadCommand command = createStagedMediaUploadMapper.toCommand(request);
        ProductMediaUploadResult result = commandBus.dispatch(command);
        ProductMediaUploadHttpResponse response = createStagedMediaUploadMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/product-uploads")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "request.merchantId")
    public ResponseEntity<ProductMediaUploadHttpResponse> createProductMediaUpload(
            @RequestBody CreateProductMediaUploadHttpRequest request
    ) {
        CreateProductMediaUploadCommand command = createProductMediaUploadMapper.toCommand(request);
        ProductMediaUploadResult result = commandBus.dispatch(command);
        ProductMediaUploadHttpResponse response = createProductMediaUploadMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/products")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "request.merchantId")
    public ResponseEntity<ProductMediaHttpResponse> replaceProductMedia(
            @RequestBody ReplaceProductMediaHttpRequest request
    ) {
        ReplaceProductMediaCommand command = replaceProductMediaMapper.toCommand(request);
        ProductMediaResult result = commandBus.dispatch(command);
        ProductMediaHttpResponse response = replaceProductMediaMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/variants/batch")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "request.merchantId")
    public ResponseEntity<SetVariantMediaHttpResponse> setVariantMedia(
            @RequestBody SetVariantMediaHttpRequest request
    ) {
        SetVariantMediaCommand command = setVariantMediaMapper.toCommand(request);
        SetVariantMediaResult result = commandBus.dispatch(command);
        SetVariantMediaHttpResponse response = setVariantMediaMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
