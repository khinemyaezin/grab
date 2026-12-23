package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Objects;

@RestController
@RequestMapping("/api/v1/catalog")
public class SellerCatalogRootController {

    private final SellerCatalogCapabilityResolver capabilityResolver;

    public SellerCatalogRootController(SellerCatalogCapabilityResolver capabilityResolver) {
        this.capabilityResolver = Objects.requireNonNull(capabilityResolver, "capabilityResolver");
    }

    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> root(
            @AuthenticationPrincipal SellerSecurityPrincipal principal
    ) {
        CatalogCapabilities capabilities = capabilityResolver.resolve(principal);
        RepresentationModel<?> model = new RepresentationModel<>();
        model.add(SellerDiscoveryApiLinks.catalogRoot().withSelfRel());

        if (capabilities.canReadCatalog()) {
            model.add(SellerProductApiLinks.listProducts());
            model.add(SellerProductApiLinks.searchProducts(null, null, null, null, null, null));
            model.add(SellerProductApiLinks.getProduct(null));
            model.add(SellerCategoryApiLinks.getLeafNodes(null, capabilities.categoryListingRestrictionFilter()));
            model.add(SellerCategoryApiLinks.getCategoryTree(null));

            if (capabilities.canManageVariantMatrix()) {
                model.add(SellerProductApiLinks.getVariant(null, null));
                model.add(SellerVariantOptionApiLinks.listVariantOptions(null, null));
                model.add(SellerVariantOptionApiLinks.listVariantTypes(null));
                model.add(SellerVariantOptionApiLinks.generateVariationMatrix());
            }

            if (capabilities.quickListingMode()) {
                model.add(SellerProductApiLinks.getQuickListingContext());
                model.add(SellerProductApiLinks.getQuickListing(null));
            }
        }

        if (capabilities.canWriteCatalog()) {
            model.add(SellerProductApiLinks.createStagedMediaUpload());
            model.add(SellerWorkflowApiLinks.createSellableProduct());
            model.add(SellerWorkflowApiLinks.getCreateSellableProduct(null));
            model.add(SellerWorkflowApiLinks.updateSellableProduct());
            model.add(SellerWorkflowApiLinks.getUpdateSellableProduct(null));

            if (capabilities.canWriteVariantMatrix()) {
                model.add(SellerProductApiLinks.createProduct());
                model.add(SellerProductApiLinks.createProductMediaUpload(null));
                model.add(SellerProductApiLinks.replaceProductMedia(null));
                model.add(SellerProductApiLinks.replaceProductDescriptions(null));
                model.add(SellerProductApiLinks.batchVariantImages(null, null));
                model.add(SellerWorkflowApiLinks.updateProductVariant());
                model.add(SellerWorkflowApiLinks.getUpdateProductVariant(null));
            }
        }

        return ResponseEntity.ok(model);
    }
}
