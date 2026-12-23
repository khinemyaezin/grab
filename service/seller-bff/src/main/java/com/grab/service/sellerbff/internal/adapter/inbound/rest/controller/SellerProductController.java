package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.ProductModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.ProductSummaryModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.VariantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.ReplaceProductDescriptionsRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.RestoreProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateProductStatusRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductModerationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductSummaryResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ReplaceProductDescriptionsResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.CatalogCapabilities;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerCatalogCapabilityResolver;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProductCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProductQueryService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.PagedModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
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
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/catalog/products")
@RequiredArgsConstructor
public class SellerProductController {

    private final SellerProductCommandService productCommandService;
    private final SellerProductQueryService productQueryService;
    private final ProductModelAssembler productModelAssembler;
    private final ProductSummaryModelAssembler productSummaryModelAssembler;
    private final VariantModelAssembler variantModelAssembler;
    private final SellerCatalogCapabilityResolver capabilityResolver;

    @PostMapping
    @Operation(description = "HAL relation create-product creates a product. Follow get-product in the result to retrieve it.")
    public ResponseEntity<EntityModel<ProductResponse>> createProduct(
            @Valid @RequestBody CreateProductRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        ProductResponse response = productCommandService.createProduct(principal.requiredScopeId(), request);
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.id())
                .toUri();
        return ResponseEntity.created(location).body(productModelAssembler.toCommandModel(response, capabilities));
    }

    @GetMapping("/{productId}")
    public ResponseEntity<EntityModel<ProductResponse>> getProduct(
            @PathVariable String productId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        return productQueryService.getProduct(principal.requiredScopeId(), productId)
                .map(product -> productModelAssembler.toModel(product, capabilities))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/by-slug/{slug}")
    public ResponseEntity<EntityModel<ProductResponse>> getProductBySlug(
            @PathVariable String slug,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        return productQueryService.getProductBySlug(principal.requiredScopeId(), slug)
                .map(product -> productModelAssembler.toModel(product, capabilities))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    @Operation(description = "HAL discovery uses list-products for the default collection and search-products for filtered queries.")
    public ResponseEntity<PagedModel<EntityModel<ProductSummaryResponse>>> searchProducts(
            @AuthenticationPrincipal SellerSecurityPrincipal principal,
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String variantStatus,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) String productStatus,
            @RequestParam(required = false, defaultValue = "0") Integer page,
            @RequestParam(required = false, defaultValue = "20") Integer size) {
        int resolvedPage = page != null ? page : 0;
        int resolvedSize = size != null ? size : 20;
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        Page<ProductSummaryResponse> productPage = productQueryService.searchProducts(
                principal.requiredScopeId(), query, variantStatus, categoryId, productStatus, resolvedPage, resolvedSize);
        return ResponseEntity.ok(productSummaryModelAssembler.toPageModel(
                productPage, query, variantStatus, categoryId, productStatus, resolvedPage, resolvedSize, capabilities));
    }

    @PutMapping("/{productId}")
    public ResponseEntity<EntityModel<ProductResponse>> updateProduct(
            @PathVariable String productId,
            @Valid @RequestBody UpdateProductRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        ProductResponse response = productCommandService.updateProduct(
                principal.requiredScopeId(), productId, request);
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        return ResponseEntity.ok(productModelAssembler.toCommandModel(response, capabilities));
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> deleteProduct(
            @PathVariable String productId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        productCommandService.deleteProduct(principal.requiredScopeId(), productId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{productId}/status")
    public ResponseEntity<EntityModel<ProductResponse>> updateProductStatus(
            @PathVariable String productId,
            @Valid @RequestBody UpdateProductStatusRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        ProductResponse response = productCommandService.updateProductStatus(
                principal.requiredScopeId(), productId, request);
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        return ResponseEntity.ok(productModelAssembler.toCommandModel(response, capabilities));
    }

    @PutMapping("/{productId}/descriptions")
    public ResponseEntity<EntityModel<ReplaceProductDescriptionsResponse>> replaceProductDescriptions(
            @PathVariable String productId,
            @Valid @RequestBody ReplaceProductDescriptionsRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        ReplaceProductDescriptionsResponse response = productCommandService.replaceProductDescriptions(
                principal.requiredScopeId(), productId, request);
        EntityModel<ReplaceProductDescriptionsResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getProduct(productId),
                SellerProductApiLinks.replaceProductDescriptions(productId)
        );
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{productId}/publish")
    public ResponseEntity<EntityModel<ProductModerationResponse>> publishProduct(
            @PathVariable String productId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        ProductModerationResponse response = productCommandService.moderateProduct(
                principal.requiredScopeId(), productId, "PUBLISH", null, null);
        EntityModel<ProductModerationResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getProduct(productId)
        );
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{productId}/suspend")
    public ResponseEntity<EntityModel<ProductModerationResponse>> suspendProduct(
            @PathVariable String productId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        ProductModerationResponse response = productCommandService.moderateProduct(
                principal.requiredScopeId(), productId, "SUSPEND", null, null);
        EntityModel<ProductModerationResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getProduct(productId)
        );
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{productId}/restore")
    public ResponseEntity<EntityModel<ProductModerationResponse>> restoreProduct(
            @PathVariable String productId,
            @RequestBody(required = false) RestoreProductRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        String targetStatus = request == null ? null : request.targetStatus();
        ProductModerationResponse response = productCommandService.moderateProduct(
                principal.requiredScopeId(), productId, "RESTORE", null, targetStatus);
        EntityModel<ProductModerationResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getProduct(productId)
        );
        return ResponseEntity.ok(model);
    }

    @GetMapping("/{productId}/variants/{variantId}")
    public ResponseEntity<EntityModel<VariantResponse>> getVariant(
            @PathVariable String productId,
            @PathVariable String variantId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        return productQueryService.getVariant(principal.requiredScopeId(), productId, variantId)
                .map(v -> variantModelAssembler.toModel(v, productId))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{productId}/variants/{variantId}")
    public ResponseEntity<Void> deleteVariant(
            @PathVariable String productId,
            @PathVariable String variantId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        productCommandService.deleteVariant(principal.requiredScopeId(), productId, variantId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{productId}/variants/{variantId}/restore")
    public ResponseEntity<Void> restoreVariant(
            @PathVariable String productId,
            @PathVariable String variantId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        productCommandService.restoreVariant(principal.requiredScopeId(), productId, variantId);
        return ResponseEntity.noContent().build();
    }
}
