package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingDetailResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerCategoryApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerWorkflowApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerQuickListingQueryService;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.Optional;

@RestController
public class SellerQuickListingController {

    private final SellerQuickListingQueryService queryService;

    public SellerQuickListingController(SellerQuickListingQueryService queryService) {
        this.queryService = queryService;
    }

    @GetMapping("/api/v1/catalog/quick-listing-context")
    @Operation(description = "Returns quick-listing readiness, region currency, storefront link, and Home Dispatch status.")
    public ResponseEntity<EntityModel<QuickListingContextResponse>> getQuickListingContext(
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        QuickListingContextResponse response = queryService.getContext(merchantId);
        EntityModel<QuickListingContextResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getQuickListingContext().withSelfRel(),
                SellerCategoryApiLinks.getLeafNodes(null, "OPEN"),
                SellerWorkflowApiLinks.createSellableProduct(),
                SellerProductApiLinks.createStagedMediaUpload()
        );
        return ResponseEntity.ok(model);
    }

    @GetMapping("/api/v1/products/{productId}/quick-listing")
    @Operation(description = "Retrieves a single-variant listing pre-populated for quick edit.")
    public ResponseEntity<EntityModel<QuickListingDetailResponse>> getQuickListing(
            @PathVariable String productId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        Optional<QuickListingDetailResponse> found = queryService.getQuickListing(merchantId, productId);
        if (found.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        QuickListingDetailResponse response = found.orElseThrow();
        EntityModel<QuickListingDetailResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getQuickListing(productId).withSelfRel(),
                SellerWorkflowApiLinks.updateSellableProduct(),
                SellerProductApiLinks.getProduct(productId),
                SellerCategoryApiLinks.getLeafNodes(null, "OPEN")
        );
        return ResponseEntity.ok(model);
    }
}
