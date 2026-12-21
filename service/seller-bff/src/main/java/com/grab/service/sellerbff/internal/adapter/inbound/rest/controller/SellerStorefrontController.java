package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.StorefrontModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateStorefrontMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateStorefrontRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.StorefrontLifecycleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateStorefrontRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import com.merchant.application.security.MerchantAuthorityManifest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/merchants/{merchantId}/storefronts")
@RequiredArgsConstructor
public class SellerStorefrontController {

    private final SellerMerchantCommandService commandService;
    private final SellerMerchantQueryService queryService;
    private final StorefrontModelAssembler modelAssembler;

    @PostMapping
    public ResponseEntity<EntityModel<StorefrontResponse>> createStorefront(
            @PathVariable String merchantId,
            @Valid @RequestBody CreateStorefrontRequest request,
            Authentication authentication
    ) {
        StorefrontResponse response = commandService.createStorefront(merchantId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.storefrontId())
                .toUri();
        return ResponseEntity.created(location).body(modelAssembler.toCommandModel(response, hasWriteAuthority(authentication)));
    }

    @GetMapping("/{storefrontId}")
    public ResponseEntity<EntityModel<StorefrontResponse>> getStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            Authentication authentication
    ) {
        boolean canWrite = hasWriteAuthority(authentication);
        return queryService.getStorefront(merchantId, storefrontId)
                .map(response -> modelAssembler.toModel(response, canWrite))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<StorefrontResponse>>> listStorefronts(
            @PathVariable String merchantId,
            Authentication authentication
    ) {
        List<StorefrontResponse> results = queryService.listStorefronts(merchantId);
        return ResponseEntity.ok(modelAssembler.listStorefrontsModel(results, merchantId, hasWriteAuthority(authentication)));
    }

    @PatchMapping("/{storefrontId}")
    public ResponseEntity<EntityModel<StorefrontResponse>> updateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody UpdateStorefrontRequest request,
            Authentication authentication
    ) {
        StorefrontResponse response = commandService.updateStorefront(merchantId, storefrontId, request);
        return ResponseEntity.ok(modelAssembler.toCommandModel(response, hasWriteAuthority(authentication)));
    }

    @PostMapping("/{storefrontId}/media/uploads")
    public ResponseEntity<EntityModel<StorefrontMediaUploadResponse>> createMediaUpload(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody CreateStorefrontMediaUploadRequest request,
            Authentication authentication
    ) {
        StorefrontMediaUploadResponse response =
                commandService.createStorefrontMediaUpload(merchantId, storefrontId, request);
        return ResponseEntity.ok(EntityModel.of(response));
    }

    @PostMapping("/{storefrontId}/activate")
    public ResponseEntity<EntityModel<StorefrontResponse>> activateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            Authentication authentication
    ) {
        StorefrontResponse response = commandService.activateStorefront(merchantId, storefrontId);
        return ResponseEntity.ok(modelAssembler.toCommandModel(response, hasWriteAuthority(authentication)));
    }

    @PostMapping("/{storefrontId}/suspend")
    public ResponseEntity<EntityModel<StorefrontResponse>> suspendStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody StorefrontLifecycleRequest request,
            Authentication authentication
    ) {
        StorefrontResponse response = commandService.suspendStorefront(merchantId, storefrontId, request);
        return ResponseEntity.ok(modelAssembler.toCommandModel(response, hasWriteAuthority(authentication)));
    }

    @PostMapping("/{storefrontId}/reactivate")
    public ResponseEntity<EntityModel<StorefrontResponse>> reactivateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            Authentication authentication
    ) {
        StorefrontResponse response = commandService.reactivateStorefront(merchantId, storefrontId);
        return ResponseEntity.ok(modelAssembler.toCommandModel(response, hasWriteAuthority(authentication)));
    }

    @PostMapping("/{storefrontId}/close")
    public ResponseEntity<EntityModel<StorefrontResponse>> closeStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody StorefrontLifecycleRequest request,
            Authentication authentication
    ) {
        StorefrontResponse response = commandService.closeStorefront(merchantId, storefrontId, request);
        return ResponseEntity.ok(modelAssembler.toCommandModel(response, hasWriteAuthority(authentication)));
    }

    private boolean hasWriteAuthority(Authentication authentication) {
        return authentication != null
                && authentication.getAuthorities() != null
                && authentication.getAuthorities().stream()
                .anyMatch(granted -> MerchantAuthorityManifest.STOREFRONT_WRITE.equals(granted.getAuthority()));
    }
}
