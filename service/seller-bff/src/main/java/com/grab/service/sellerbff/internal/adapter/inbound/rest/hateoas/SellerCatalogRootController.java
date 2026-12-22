package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog")
public class SellerCatalogRootController {

    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> root() {
        RepresentationModel<?> model = new RepresentationModel<>();
        model.add(SellerDiscoveryApiLinks.catalogRoot().withSelfRel());

        model.add(SellerProductApiLinks.listProducts());
        model.add(SellerProductApiLinks.searchProducts(null, null, null, null, null, null));
        model.add(SellerProductApiLinks.getProduct(null));
        model.add(SellerProductApiLinks.getVariant(null, null));
        model.add(SellerProductApiLinks.createProduct());
        model.add(SellerProductApiLinks.createStagedMediaUpload());
        model.add(SellerProductApiLinks.createProductMediaUpload(null));
        model.add(SellerProductApiLinks.replaceProductMedia(null));
        model.add(SellerProductApiLinks.replaceProductDescriptions(null));
        model.add(SellerProductApiLinks.batchVariantImages(null, null));
        model.add(SellerWorkflowApiLinks.createSellableProduct());
        model.add(SellerWorkflowApiLinks.getCreateSellableProduct(null));
        model.add(SellerWorkflowApiLinks.updateSellableProduct());
        model.add(SellerWorkflowApiLinks.getUpdateSellableProduct(null));
        model.add(SellerProductApiLinks.getQuickListingContext());
        model.add(SellerProductApiLinks.getQuickListing(null));
        model.add(SellerWorkflowApiLinks.updateProductVariant());
        model.add(SellerWorkflowApiLinks.getUpdateProductVariant(null));

        model.add(SellerCategoryApiLinks.getLeafNodes(null, null));
        model.add(SellerCategoryApiLinks.getCategoryTree(null));

        model.add(SellerVariantOptionApiLinks.listVariantOptions(null, null));
        model.add(SellerVariantOptionApiLinks.listVariantTypes(null));
        model.add(SellerVariantOptionApiLinks.generateVariationMatrix());

        return ResponseEntity.ok(model);
    }
}
