package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerCategoryApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class ProductModelAssembler implements RepresentationModelAssembler<ProductResponse, EntityModel<ProductResponse>> {

    @Override
    public EntityModel<ProductResponse> toModel(ProductResponse response) {
        return assemble(response, true);
    }

    public EntityModel<ProductResponse> toCommandModel(ProductResponse response) {
        return assemble(response, false);
    }

    private EntityModel<ProductResponse> assemble(ProductResponse response, boolean canonicalRead) {
        if (response == null) {
            return null;
        }
        EntityModel<ProductResponse> model = EntityModel.of(response);
        if (response.id() != null) {
            String productId = response.id();
            Link retrieval = SellerProductApiLinks.getProduct(productId);
            model.add(canonicalRead ? retrieval.withSelfRel() : retrieval);
            model.add(SellerProductApiLinks.updateProduct(productId));
            model.add(SellerProductApiLinks.updateProductStatus(productId));
            model.add(SellerProductApiLinks.createProductMediaUpload(productId));
            model.add(SellerProductApiLinks.replaceProductMedia(productId));
            model.add(SellerProductApiLinks.replaceProductDescriptions(productId));
            String status = response.status();
            if ("ARCHIVED".equalsIgnoreCase(status)) {
                model.add(SellerProductApiLinks.restoreProduct(productId));
            } else {
                model.add(SellerProductApiLinks.deleteProduct(productId));
            }
            if ("DRAFT".equalsIgnoreCase(status)) {
                model.add(SellerProductApiLinks.publishProduct(productId));
            } else if ("ACTIVE".equalsIgnoreCase(status)) {
                model.add(SellerProductApiLinks.suspendProduct(productId));
            } else if ("SUSPENDED".equalsIgnoreCase(status)) {
                model.add(SellerProductApiLinks.restoreProduct(productId));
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
}
