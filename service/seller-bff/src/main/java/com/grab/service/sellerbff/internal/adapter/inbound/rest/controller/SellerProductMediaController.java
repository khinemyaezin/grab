package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.ProductMediaUploadModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.BatchVariantImagesRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateProductMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.ReplaceProductMediaRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.BatchVariantImagesResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ReplaceProductMediaResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProductCommandService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog/media")
@RequiredArgsConstructor
public class SellerProductMediaController {

    private final SellerProductCommandService productCommandService;
    private final ProductMediaUploadModelAssembler mediaUploadModelAssembler;

    @PostMapping("/staged-uploads")
    @Operation(description = "HAL relation create-staged-media-upload authorizes a staged product media upload.")
    public ResponseEntity<EntityModel<ProductMediaUploadResponse>> createStagedMediaUpload(
            @Valid @RequestBody CreateProductMediaUploadRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        ProductMediaUploadResponse response = productCommandService.createStagedMediaUpload(merchantId, request);
        EntityModel<ProductMediaUploadResponse> model = mediaUploadModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/products/{productId}/uploads")
    @Operation(description = "HAL relation create-product-media-upload authorizes a product media upload.")
    public ResponseEntity<EntityModel<ProductMediaUploadResponse>> createProductMediaUpload(
            @PathVariable String productId,
            @Valid @RequestBody CreateProductMediaUploadRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        ProductMediaUploadResponse response = productCommandService.createProductMediaUpload(
                merchantId, productId, request);
        EntityModel<ProductMediaUploadResponse> model = mediaUploadModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }

    @PutMapping("/products/{productId}")
    @Operation(description = "HAL relation replace-product-media replaces product gallery media.")
    public ResponseEntity<EntityModel<ReplaceProductMediaResponse>> replaceProductMedia(
            @PathVariable String productId,
            @Valid @RequestBody ReplaceProductMediaRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        ReplaceProductMediaResponse response = productCommandService.replaceProductMedia(
                merchantId, productId, request);
        EntityModel<ReplaceProductMediaResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getProduct(productId),
                SellerProductApiLinks.replaceProductMedia(productId)
        );
        return ResponseEntity.ok(model);
    }

    @PostMapping("/products/{productId}/variants/{variantId}/batch")
    @Operation(description = "HAL relation batch-variant-images assigns media images and thumbnail to a variant.")
    public ResponseEntity<EntityModel<BatchVariantImagesResponse>> batchVariantImages(
            @PathVariable String productId,
            @PathVariable String variantId,
            @Valid @RequestBody BatchVariantImagesRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        BatchVariantImagesResponse response = productCommandService.setVariantMedia(
                merchantId, productId, variantId, request);
        EntityModel<BatchVariantImagesResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getVariant(productId, variantId),
                SellerProductApiLinks.batchVariantImages(productId, variantId)
        );
        return ResponseEntity.ok(model);
    }
}
