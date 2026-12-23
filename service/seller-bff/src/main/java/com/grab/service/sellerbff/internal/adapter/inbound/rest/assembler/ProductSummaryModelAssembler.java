package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductSummaryResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.CatalogCapabilities;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerWorkflowApiLinks;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductSummaryModelAssembler implements RepresentationModelAssembler<ProductSummaryResponse, EntityModel<ProductSummaryResponse>> {

    private static final CatalogCapabilities DEFAULT_FULL_CAPABILITIES =
            new CatalogCapabilities(true, true, false, true, true);

    @Override
    public EntityModel<ProductSummaryResponse> toModel(ProductSummaryResponse summary) {
        return toModel(summary, DEFAULT_FULL_CAPABILITIES);
    }

    public EntityModel<ProductSummaryResponse> toModel(
            ProductSummaryResponse summary,
            CatalogCapabilities capabilities
    ) {
        if (summary == null) {
            return null;
        }
        CatalogCapabilities effective = capabilities != null ? capabilities : DEFAULT_FULL_CAPABILITIES;
        EntityModel<ProductSummaryResponse> model = EntityModel.of(summary);
        if (summary.productId() != null) {
            String productId = summary.productId();
            model.add(SellerProductApiLinks.getProduct(productId));
            boolean archived = "ARCHIVED".equalsIgnoreCase(summary.status());
            if (effective.canWriteCatalog()) {
                if (archived) {
                    model.add(SellerProductApiLinks.restoreProduct(productId));
                } else {
                    model.add(SellerProductApiLinks.deleteProduct(productId));
                    if (effective.quickListingMode()) {
                        model.add(SellerProductApiLinks.getQuickListing(productId));
                    }
                }
            }
        }
        return model;
    }

    public PagedModel<EntityModel<ProductSummaryResponse>> toPageModel(
            Page<ProductSummaryResponse> products,
            String query,
            String variantStatus,
            String categoryId,
            String productStatus,
            int page,
            int size,
            CatalogCapabilities capabilities
    ) {
        CatalogCapabilities effective = capabilities != null ? capabilities : DEFAULT_FULL_CAPABILITIES;
        List<EntityModel<ProductSummaryResponse>> items = products.getContent().stream()
                .map(summary -> toModel(summary, effective))
                .toList();
        PagedModel.PageMetadata metadata = new PagedModel.PageMetadata(size, page, products.getTotalElements());
        PagedModel<EntityModel<ProductSummaryResponse>> model = PagedModel.of(items, metadata);
        model.add(SellerProductApiLinks.searchProducts(query, variantStatus, categoryId, productStatus, page, size)
                .expand()
                .withSelfRel());
        model.add(SellerProductApiLinks.listProducts());
        model.add(SellerProductApiLinks.searchProducts(null, null, null, null, null, null));
        if (effective.canWriteCatalog()) {
            model.add(SellerWorkflowApiLinks.createSellableProduct());
            if (effective.canWriteVariantMatrix()) {
                model.add(SellerProductApiLinks.createProduct());
            }
        }
        if (products.hasPrevious()) {
            model.add(SellerProductApiLinks.searchProducts(query, variantStatus, categoryId, productStatus, page - 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.PREV));
        }
        if (products.hasNext()) {
            model.add(SellerProductApiLinks.searchProducts(query, variantStatus, categoryId, productStatus, page + 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.NEXT));
        }
        return model;
    }
}
