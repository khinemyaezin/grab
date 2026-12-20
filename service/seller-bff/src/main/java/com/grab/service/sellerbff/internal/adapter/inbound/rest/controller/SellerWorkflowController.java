package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.CreateSellableProductModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.UpdateProductVariantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.UpdateSellableProductModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateProductVariantRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateProductVariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerWorkflowCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerWorkflowQueryService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/workflows")
public class SellerWorkflowController {

    private final SellerWorkflowCommandService workflowCommandService;
    private final SellerWorkflowQueryService workflowQueryService;
    private final CreateSellableProductModelAssembler createModelAssembler;
    private final UpdateSellableProductModelAssembler updateModelAssembler;
    private final UpdateProductVariantModelAssembler updateVariantModelAssembler;

    public SellerWorkflowController(
            SellerWorkflowCommandService workflowCommandService,
            SellerWorkflowQueryService workflowQueryService,
            CreateSellableProductModelAssembler createModelAssembler,
            UpdateSellableProductModelAssembler updateModelAssembler,
            UpdateProductVariantModelAssembler updateVariantModelAssembler
    ) {
        this.workflowCommandService = workflowCommandService;
        this.workflowQueryService = workflowQueryService;
        this.createModelAssembler = createModelAssembler;
        this.updateModelAssembler = updateModelAssembler;
        this.updateVariantModelAssembler = updateVariantModelAssembler;
    }

    @PostMapping("/create-sellable-product")
    @Operation(description = "Starts the create-sellable-product workflow. Follow get-create-sellable-product to poll status.")
    public ResponseEntity<EntityModel<CreateSellableProductResponse>> createSellableProduct(
            @Valid @RequestBody CreateSellableProductRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        String actorId = principal.requiredPlatformUserId();
        CreateSellableProductResponse response = workflowCommandService.startCreateSellableProduct(
                merchantId,
                actorId,
                request
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{workflowId}")
                .buildAndExpand(response.workflowId())
                .toUri();
        EntityModel<CreateSellableProductResponse> model = createModelAssembler.toCommandModel(response);
        return ResponseEntity.accepted().location(location).body(model);
    }

    @GetMapping("/create-sellable-product/{workflowId}")
    @Operation(description = "Retrieves the current execution status and result for a create-sellable-product workflow.")
    public ResponseEntity<EntityModel<CreateSellableProductResponse>> getCreateSellableProduct(
            @PathVariable String workflowId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        Optional<CreateSellableProductResponse> found = workflowQueryService.getCreateSellableProduct(
                merchantId,
                workflowId
        );
        if (found.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        CreateSellableProductResponse response = found.orElseThrow();
        EntityModel<CreateSellableProductResponse> model = createModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/update-sellable-product")
    @Operation(description = "Starts the update-sellable-product workflow. Follow get-update-sellable-product to poll status.")
    public ResponseEntity<EntityModel<UpdateSellableProductResponse>> updateSellableProduct(
            @Valid @RequestBody UpdateSellableProductRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        String actorId = principal.requiredPlatformUserId();
        UpdateSellableProductResponse response = workflowCommandService.startUpdateSellableProduct(
                merchantId,
                actorId,
                request
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{workflowId}")
                .buildAndExpand(response.workflowId())
                .toUri();
        EntityModel<UpdateSellableProductResponse> model = updateModelAssembler.toCommandModel(response);
        return ResponseEntity.accepted().location(location).body(model);
    }

    @GetMapping("/update-sellable-product/{workflowId}")
    @Operation(description = "Retrieves the current execution status and result for an update-sellable-product workflow.")
    public ResponseEntity<EntityModel<UpdateSellableProductResponse>> getUpdateSellableProduct(
            @PathVariable String workflowId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        Optional<UpdateSellableProductResponse> found = workflowQueryService.getUpdateSellableProduct(
                merchantId,
                workflowId
        );
        if (found.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        UpdateSellableProductResponse response = found.orElseThrow();
        EntityModel<UpdateSellableProductResponse> model = updateModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/update-product-variant")
    @Operation(description = "Starts the update-product-variant workflow. Follow get-update-product-variant to poll status.")
    public ResponseEntity<EntityModel<UpdateProductVariantResponse>> updateProductVariant(
            @Valid @RequestBody UpdateProductVariantRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        String actorId = principal.requiredPlatformUserId();
        UpdateProductVariantResponse response = workflowCommandService.startUpdateProductVariant(
                merchantId,
                actorId,
                request
        );
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{workflowId}")
                .buildAndExpand(response.workflowId())
                .toUri();
        EntityModel<UpdateProductVariantResponse> model = updateVariantModelAssembler.toCommandModel(response);
        return ResponseEntity.accepted().location(location).body(model);
    }

    @GetMapping("/update-product-variant/{workflowId}")
    @Operation(description = "Retrieves the current execution status and result for an update-product-variant workflow.")
    public ResponseEntity<EntityModel<UpdateProductVariantResponse>> getUpdateProductVariant(
            @PathVariable String workflowId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        Optional<UpdateProductVariantResponse> found = workflowQueryService.getUpdateProductVariant(
                merchantId,
                workflowId
        );
        if (found.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        UpdateProductVariantResponse response = found.orElseThrow();
        EntityModel<UpdateProductVariantResponse> model = updateVariantModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }
}
