package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.CatalogCapabilities;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerCategoryApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerWorkflowApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductModelAssembler implements RepresentationModelAssembler<ProductResponse, EntityModel<ProductResponse>> {

    private static final String STATUS_ARCHIVED = "ARCHIVED";
    private static final String STATUS_ACTIVE = "ACTIVE";
    private static final String STATUS_DRAFT = "DRAFT";
    private static final String STATUS_SUSPENDED = "SUSPENDED";

    private static final CatalogCapabilities DEFAULT_FULL_CAPABILITIES =
            new CatalogCapabilities(true, true, false, true, true);

    @Override
    public EntityModel<ProductResponse> toModel(ProductResponse response) {
        return toModel(response, DEFAULT_FULL_CAPABILITIES);
    }

    public EntityModel<ProductResponse> toModel(ProductResponse response, CatalogCapabilities capabilities) {
        return assemble(response, true, capabilities);
    }

    public EntityModel<ProductResponse> toCommandModel(ProductResponse response, CatalogCapabilities capabilities) {
        return assemble(response, false, capabilities);
    }

    private EntityModel<ProductResponse> assemble(
            ProductResponse response,
            boolean canonicalRead,
            CatalogCapabilities capabilities
    ) {
        if (response == null) {
            return null;
        }
        CatalogCapabilities effective = capabilities != null ? capabilities : DEFAULT_FULL_CAPABILITIES;
        EntityModel<ProductResponse> model = EntityModel.of(response);
        if (response.id() != null) {
            String productId = response.id();
            Link retrieval = SellerProductApiLinks.getProduct(productId);
            model.add(canonicalRead ? retrieval.withSelfRel() : retrieval);

            String status = response.status();
            boolean archived = STATUS_ARCHIVED.equalsIgnoreCase(status);
            if (effective.canWriteCatalog()) {
                if (archived) {
                    model.add(SellerProductApiLinks.restoreProduct(productId));
                } else {
                    model.add(SellerProductApiLinks.deleteProduct(productId));
                    model.add(SellerWorkflowApiLinks.updateSellableProduct());
                    if (STATUS_DRAFT.equalsIgnoreCase(status) || STATUS_SUSPENDED.equalsIgnoreCase(status)) {
                        model.add(SellerProductApiLinks.publishProduct(productId));
                    } else if (STATUS_ACTIVE.equalsIgnoreCase(status)) {
                        model.add(SellerProductApiLinks.suspendProduct(productId));
                    }
                    if (effective.quickListingMode() && countActiveVariants(response.variants()) == 1) {
                        model.add(SellerProductApiLinks.getQuickListing(productId));
                    }
                    if (effective.canWriteVariantMatrix()) {
                        model.add(SellerProductApiLinks.updateProduct(productId));
                        model.add(SellerProductApiLinks.updateProductStatus(productId));
                        model.add(SellerProductApiLinks.createProductMediaUpload(productId));
                        model.add(SellerProductApiLinks.replaceProductMedia(productId));
                        model.add(SellerProductApiLinks.replaceProductDescriptions(productId));
                    }
                }
            }
        }
        if (response.slug() != null) {
            model.add(SellerProductApiLinks.getProductBySlug(response.slug()));
        }
        if (response.categoryId() != null) {
            model.add(SellerCategoryApiLinks.getCategory(response.categoryId()));
        }
        model.add(SellerProductApiLinks.listProducts());
        model.add(SellerProductApiLinks.searchProducts(null, null, null, null, null, null));
        return model;
    }

    private static long countActiveVariants(List<VariantResponse> variants) {
        if (variants == null || variants.isEmpty()) {
            return 0;
        }
        return variants.stream()
                .filter(variant -> variant.status() == null || STATUS_ACTIVE.equalsIgnoreCase(variant.status()))
                .count();
    }
}
