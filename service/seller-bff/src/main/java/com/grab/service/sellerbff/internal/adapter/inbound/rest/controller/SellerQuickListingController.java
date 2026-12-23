package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.QuickListingDetailResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.CatalogCapabilities;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerCatalogCapabilityResolver;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/catalog/products")
public class SellerQuickListingController {

    private static final String READINESS_READY = "READY";
    private static final String STATUS_ARCHIVED = "ARCHIVED";

    private final SellerQuickListingQueryService queryService;
    private final SellerCatalogCapabilityResolver capabilityResolver;

    public SellerQuickListingController(
            SellerQuickListingQueryService queryService,
            SellerCatalogCapabilityResolver capabilityResolver
    ) {
        this.queryService = Objects.requireNonNull(queryService, "queryService");
        this.capabilityResolver = Objects.requireNonNull(capabilityResolver, "capabilityResolver");
    }

    @GetMapping("/quick-listing-context")
    @Operation(description = "Returns quick-listing readiness, region currency, storefront link, and Home Dispatch status.")
    public ResponseEntity<EntityModel<QuickListingContextResponse>> getQuickListingContext(
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        QuickListingContextResponse response = queryService.getContext(merchantId);
        EntityModel<QuickListingContextResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getQuickListingContext().withSelfRel(),
                SellerCategoryApiLinks.getLeafNodes(null, capabilities.categoryListingRestrictionFilter())
        );
        if (READINESS_READY.equalsIgnoreCase(response.provisioningReadiness()) && capabilities.canWriteCatalog()) {
            model.add(SellerWorkflowApiLinks.createSellableProduct());
            model.add(SellerProductApiLinks.createStagedMediaUpload());
        }
        return ResponseEntity.ok(model);
    }

    @GetMapping("/{productId}/quick-listing")
    @Operation(description = "Retrieves a single-variant listing pre-populated for quick edit.")
    public ResponseEntity<EntityModel<QuickListingDetailResponse>> getQuickListing(
            @PathVariable String productId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        String merchantId = principal.requiredScopeId();
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        Optional<QuickListingDetailResponse> found = queryService.getQuickListing(merchantId, productId);
        if (found.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        QuickListingDetailResponse response = found.orElseThrow();
        EntityModel<QuickListingDetailResponse> model = EntityModel.of(
                response,
                SellerProductApiLinks.getQuickListing(productId).withSelfRel(),
                SellerProductApiLinks.getProduct(productId),
                SellerCategoryApiLinks.getLeafNodes(null, capabilities.categoryListingRestrictionFilter())
        );
        boolean editable = response.quickListingSupported()
                && !STATUS_ARCHIVED.equalsIgnoreCase(response.status())
                && capabilities.canWriteCatalog();
        if (editable) {
            model.add(SellerWorkflowApiLinks.updateSellableProduct());
        }
        return ResponseEntity.ok(model);
    }
}
