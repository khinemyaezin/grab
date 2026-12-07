package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.CreateSellableProductModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateSellableProductRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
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
    private final CreateSellableProductModelAssembler modelAssembler;

    public SellerWorkflowController(
            SellerWorkflowCommandService workflowCommandService,
            SellerWorkflowQueryService workflowQueryService,
            CreateSellableProductModelAssembler modelAssembler
    ) {
        this.workflowCommandService = workflowCommandService;
        this.workflowQueryService = workflowQueryService;
        this.modelAssembler = modelAssembler;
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
        EntityModel<CreateSellableProductResponse> model = modelAssembler.toCommandModel(response);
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
        EntityModel<CreateSellableProductResponse> model = modelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }
}
