package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.StorefrontMediaUploadModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.StorefrontModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateStorefrontMediaUploadRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateStorefrontRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.StorefrontLifecycleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateStorefrontRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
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
    private final StorefrontMediaUploadModelAssembler mediaUploadModelAssembler;

    @PostMapping
    public ResponseEntity<EntityModel<StorefrontResponse>> createStorefront(
            @PathVariable String merchantId,
            @Valid @RequestBody CreateStorefrontRequest request
    ) {
        StorefrontResponse response = commandService.createStorefront(merchantId, request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.storefrontId())
                .toUri();
        EntityModel<StorefrontResponse> model = modelAssembler.toCommandModel(response);
        return ResponseEntity.created(location).body(model);
    }

    @GetMapping("/{storefrontId}")
    public ResponseEntity<EntityModel<StorefrontResponse>> getStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId
    ) {
        return queryService.getStorefront(merchantId, storefrontId)
                .map(modelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<StorefrontResponse>>> listStorefronts(
            @PathVariable String merchantId
    ) {
        List<StorefrontResponse> results = queryService.listStorefronts(merchantId);
        CollectionModel<EntityModel<StorefrontResponse>> model =
                modelAssembler.listStorefrontsModel(results, merchantId);
        return ResponseEntity.ok(model);
    }

    @PatchMapping("/{storefrontId}")
    public ResponseEntity<EntityModel<StorefrontResponse>> updateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody UpdateStorefrontRequest request
    ) {
        StorefrontResponse response = commandService.updateStorefront(merchantId, storefrontId, request);
        EntityModel<StorefrontResponse> model = modelAssembler.toCommandModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{storefrontId}/media/uploads")
    public ResponseEntity<EntityModel<StorefrontMediaUploadResponse>> createMediaUpload(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody CreateStorefrontMediaUploadRequest request
    ) {
        StorefrontMediaUploadResponse response =
                commandService.createStorefrontMediaUpload(merchantId, storefrontId, request);
        EntityModel<StorefrontMediaUploadResponse> model =
                mediaUploadModelAssembler.toModel(response, merchantId, storefrontId);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{storefrontId}/activate")
    public ResponseEntity<EntityModel<StorefrontResponse>> activateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId
    ) {
        StorefrontResponse response = commandService.activateStorefront(merchantId, storefrontId);
        EntityModel<StorefrontResponse> model = modelAssembler.toCommandModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{storefrontId}/suspend")
    public ResponseEntity<EntityModel<StorefrontResponse>> suspendStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody StorefrontLifecycleRequest request
    ) {
        StorefrontResponse response = commandService.suspendStorefront(merchantId, storefrontId, request);
        EntityModel<StorefrontResponse> model = modelAssembler.toCommandModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{storefrontId}/reactivate")
    public ResponseEntity<EntityModel<StorefrontResponse>> reactivateStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId
    ) {
        StorefrontResponse response = commandService.reactivateStorefront(merchantId, storefrontId);
        EntityModel<StorefrontResponse> model = modelAssembler.toCommandModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{storefrontId}/close")
    public ResponseEntity<EntityModel<StorefrontResponse>> closeStorefront(
            @PathVariable String merchantId,
            @PathVariable String storefrontId,
            @Valid @RequestBody StorefrontLifecycleRequest request
    ) {
        StorefrontResponse response = commandService.closeStorefront(merchantId, storefrontId, request);
        EntityModel<StorefrontResponse> model = modelAssembler.toCommandModel(response);
        return ResponseEntity.ok(model);
    }
}
