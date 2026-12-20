package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductSummaryResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ProductSummaryModelAssembler implements RepresentationModelAssembler<ProductSummaryResponse, EntityModel<ProductSummaryResponse>> {

    @Override
    public EntityModel<ProductSummaryResponse> toModel(ProductSummaryResponse summary) {
        if (summary == null) {
            return null;
        }
        EntityModel<ProductSummaryResponse> model = EntityModel.of(summary);
        if (summary.productId() != null) {
            String productId = summary.productId();
            model.add(SellerProductApiLinks.getProduct(productId));
            if ("ARCHIVED".equalsIgnoreCase(summary.status())) {
                model.add(SellerProductApiLinks.restoreProduct(productId));
            } else {
                model.add(SellerProductApiLinks.deleteProduct(productId));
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
            int size) {
        List<EntityModel<ProductSummaryResponse>> items = products.getContent().stream()
                .map(this::toModel)
                .toList();
        PagedModel.PageMetadata metadata = new PagedModel.PageMetadata(size, page, products.getTotalElements());
        PagedModel<EntityModel<ProductSummaryResponse>> model = PagedModel.of(items, metadata);
        model.add(SellerProductApiLinks.searchProducts(query, variantStatus, categoryId, productStatus, page, size)
                .expand()
                .withSelfRel());
        model.add(SellerProductApiLinks.listProducts());
        model.add(SellerProductApiLinks.searchProducts(null, null, null, null, null, null));
        model.add(SellerProductApiLinks.createProduct());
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
