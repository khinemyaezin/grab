package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class VariantModelAssembler implements RepresentationModelAssembler<VariantResponse, EntityModel<VariantResponse>> {

    public EntityModel<VariantResponse> toModel(VariantResponse variant, String productId) {
        if (variant == null) {
            return null;
        }
        EntityModel<VariantResponse> model = EntityModel.of(variant);
        String variantId = variant.variantId() != null ? variant.variantId() : variant.id();
        if (productId != null && variantId != null) {
            model.add(SellerProductApiLinks.getVariant(productId, variantId).withSelfRel());
            model.add(SellerProductApiLinks.getProduct(productId));
            model.add(SellerProductApiLinks.batchVariantImages(productId, variantId));
            String status = variant.status();
            if ("DELETED".equalsIgnoreCase(status) || "ARCHIVED".equalsIgnoreCase(status)) {
                model.add(SellerProductApiLinks.restoreVariant(productId, variantId));
            } else {
                model.add(SellerProductApiLinks.deleteVariant(productId, variantId));
            }
        }
        return model;
    }

    @Override
    public EntityModel<VariantResponse> toModel(VariantResponse variant) {
        return toModel(variant, variant != null ? variant.productId() : null);
    }
}
