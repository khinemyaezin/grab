package com.grab.service.merchandising.catalog.internal.adapter.inbound.http;

import com.catalog.application.model.read.GetProductBySlugQuery;
import com.catalog.application.model.read.GetProductBySlugResult;
import com.catalog.application.model.read.GetProductQuery;
import com.catalog.application.model.read.GetProductResult;
import com.catalog.application.model.read.GetVariantQuery;
import com.catalog.application.model.read.GetVariantResult;
import com.catalog.application.model.read.ProductSearchQuery;
import com.catalog.application.model.read.ProductSearchResult;
import com.catalog.application.model.write.CreateProductSetCommand;
import com.catalog.application.model.write.CreateProductSetResult;
import com.catalog.application.model.write.DeleteProductCommand;
import com.catalog.application.model.write.DeleteVariantCommand;
import com.catalog.application.model.write.ModerateProductCommand;
import com.catalog.application.model.write.ModerateProductResult;
import com.catalog.application.model.write.ProductDescriptionsResult;
import com.catalog.application.model.write.ReplaceProductDescriptionsCommand;
import com.catalog.application.model.write.RestoreVariantCommand;
import com.catalog.application.model.write.UpdateProductCommand;
import com.catalog.application.model.write.UpdateProductResult;
import com.catalog.application.model.write.UpdateProductStatusCommand;
import com.catalog.application.model.write.UpdateProductStatusResult;
import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.grab.service.merchandising.catalog.internal.security.ProductScopeTargetResolver;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.contract.http.merchandising.catalog.CatalogProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CatalogVariantHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.CreateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ModerateProductHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.ModerateProductHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductDescriptionsHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ProductSummaryPageHttpResponse;
import com.grab.service.contract.http.merchandising.catalog.ReplaceProductDescriptionsHttpRequest;
import com.grab.service.contract.http.merchandising.catalog.UpdateProductHttpRequest;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.CreateProductHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.DeleteProductHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.DeleteVariantHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GetProductBySlugHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GetProductHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.GetVariantHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.ModerateProductHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.ReplaceProductDescriptionsHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.RestoreVariantHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.SearchProductsHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.UpdateProductHttpMapper;
import com.grab.service.merchandising.catalog.internal.adapter.inbound.http.mapper.UpdateProductStatusHttpMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/catalog/products")
public class CatalogProductHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final CreateProductHttpMapper createProductMapper;
    private final UpdateProductHttpMapper updateProductMapper;
    private final DeleteProductHttpMapper deleteProductMapper;
    private final UpdateProductStatusHttpMapper updateProductStatusMapper;
    private final GetProductHttpMapper getProductMapper;
    private final GetProductBySlugHttpMapper getProductBySlugMapper;
    private final SearchProductsHttpMapper searchProductsMapper;
    private final GetVariantHttpMapper getVariantMapper;
    private final ReplaceProductDescriptionsHttpMapper replaceDescriptionsMapper;
    private final ModerateProductHttpMapper moderateProductMapper;
    private final DeleteVariantHttpMapper deleteVariantMapper;
    private final RestoreVariantHttpMapper restoreVariantMapper;

    public CatalogProductHttpAdapter(
            @Qualifier("merchandisingCommandBus") CommandBus commandBus,
            @Qualifier("merchandisingQueryBus") QueryBus queryBus,
            CreateProductHttpMapper createProductMapper,
            UpdateProductHttpMapper updateProductMapper,
            DeleteProductHttpMapper deleteProductMapper,
            UpdateProductStatusHttpMapper updateProductStatusMapper,
            GetProductHttpMapper getProductMapper,
            GetProductBySlugHttpMapper getProductBySlugMapper,
            SearchProductsHttpMapper searchProductsMapper,
            GetVariantHttpMapper getVariantMapper,
            ReplaceProductDescriptionsHttpMapper replaceDescriptionsMapper,
            ModerateProductHttpMapper moderateProductMapper,
            DeleteVariantHttpMapper deleteVariantMapper,
            RestoreVariantHttpMapper restoreVariantMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.createProductMapper = createProductMapper;
        this.updateProductMapper = updateProductMapper;
        this.deleteProductMapper = deleteProductMapper;
        this.updateProductStatusMapper = updateProductStatusMapper;
        this.getProductMapper = getProductMapper;
        this.getProductBySlugMapper = getProductBySlugMapper;
        this.searchProductsMapper = searchProductsMapper;
        this.getVariantMapper = getVariantMapper;
        this.replaceDescriptionsMapper = replaceDescriptionsMapper;
        this.moderateProductMapper = moderateProductMapper;
        this.deleteVariantMapper = deleteVariantMapper;
        this.restoreVariantMapper = restoreVariantMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "request.merchantId")
    public ResponseEntity<CatalogProductHttpResponse> createProduct(@RequestBody CreateProductHttpRequest request) {
        CreateProductSetCommand command = createProductMapper.toCommand(request);
        CreateProductSetResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(createProductMapper.toResponse(result, request));
    }

    @PutMapping("/{productId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<CatalogProductHttpResponse> updateProduct(
            @PathVariable String productId,
            @RequestParam String merchantId,
            @RequestBody UpdateProductHttpRequest request) {
        UpdateProductCommand command = updateProductMapper.toCommand(merchantId, productId, request);
        UpdateProductResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(updateProductMapper.toResponse(result));
    }

    @DeleteMapping("/{productId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<Void> deleteProduct(
            @PathVariable String productId,
            @RequestParam String merchantId) {
        DeleteProductCommand command = deleteProductMapper.toCommand(merchantId, productId);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{productId}/status")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<CatalogProductHttpResponse> updateProductStatus(
            @PathVariable String productId,
            @RequestParam String merchantId,
            @RequestParam String status) {
        UpdateProductStatusCommand command = updateProductStatusMapper.toCommand(merchantId, productId, status);
        UpdateProductStatusResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(updateProductStatusMapper.toResponse(result));
    }

    @GetMapping("/{productId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<CatalogProductHttpResponse> findProductById(
            @PathVariable String productId,
            @RequestParam String merchantId) {
        GetProductQuery query = getProductMapper.toQuery(merchantId, productId);
        if (query == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            GetProductResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getProductMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping("/by-slug/{slug}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<CatalogProductHttpResponse> findProductBySlug(
            @PathVariable String slug,
            @RequestParam String merchantId) {
        GetProductBySlugQuery query = getProductBySlugMapper.toQuery(merchantId, slug);
        if (query == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            GetProductBySlugResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getProductBySlugMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping("/search")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<ProductSummaryPageHttpResponse> searchProducts(
            @RequestParam(required = false) String merchantId,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String variantStatus,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String productStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        ProductSearchQuery searchQuery = searchProductsMapper.toQuery(
                merchantId, query, variantStatus, categoryId, productStatus, page, size
        );
        Page<ProductSearchResult> results = queryBus.dispatch(searchQuery);
        ProductSummaryPageHttpResponse response = searchProductsMapper.toPageResponse(results, page, size);
        return ResponseEntity.ok(response);
    }

    @PutMapping("/{productId}/descriptions")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "request.merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<ProductDescriptionsHttpResponse> replaceDescriptions(
            @PathVariable String productId,
            @RequestBody ReplaceProductDescriptionsHttpRequest request) {
        ReplaceProductDescriptionsHttpRequest normalized = new ReplaceProductDescriptionsHttpRequest(
                request.merchantId(),
                productId,
                request.descriptions()
        );
        ReplaceProductDescriptionsCommand command = replaceDescriptionsMapper.toCommand(normalized);
        ProductDescriptionsResult result = commandBus.dispatch(command);
        ProductDescriptionsHttpResponse response = replaceDescriptionsMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{productId}/moderate")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "request.merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<ModerateProductHttpResponse> moderateProduct(
            @PathVariable String productId,
            @RequestBody ModerateProductHttpRequest request) {
        ModerateProductCommand command = moderateProductMapper.toCommand(productId, request);
        ModerateProductResult result = commandBus.dispatch(command);
        ModerateProductHttpResponse response = moderateProductMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{productId}/variants/{variantId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<Void> deleteVariant(
            @PathVariable String productId,
            @PathVariable String variantId,
            @RequestParam String merchantId) {
        DeleteVariantCommand command = deleteVariantMapper.toCommand(merchantId, productId, variantId);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{productId}/variants/{variantId}/restore")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<Void> restoreVariant(
            @PathVariable String productId,
            @PathVariable String variantId,
            @RequestParam String merchantId) {
        RestoreVariantCommand command = restoreVariantMapper.toCommand(merchantId, productId, variantId);
        commandBus.dispatch(command);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{productId}/variants/{variantId}")
    @RequireScope(
            allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            scopeId = "merchantId",
            resourceType = ProductScopeTargetResolver.RESOURCE_TYPE,
            resourceId = "productId"
    )
    public ResponseEntity<CatalogVariantHttpResponse> findVariantById(
            @PathVariable String productId,
            @PathVariable String variantId,
            @RequestParam String merchantId) {
        GetVariantQuery query = getVariantMapper.toQuery(merchantId, productId, variantId);
        if (query == null) {
            return ResponseEntity.notFound().build();
        }
        try {
            GetVariantResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getVariantMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }
}
