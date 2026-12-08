package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateProductVariantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerWorkflowApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class UpdateProductVariantModelAssembler
        implements RepresentationModelAssembler<UpdateProductVariantResponse, EntityModel<UpdateProductVariantResponse>> {

    @Override
    public EntityModel<UpdateProductVariantResponse> toModel(UpdateProductVariantResponse response) {
        return assemble(response, true);
    }

    public EntityModel<UpdateProductVariantResponse> toCommandModel(UpdateProductVariantResponse response) {
        return assemble(response, false);
    }

    private EntityModel<UpdateProductVariantResponse> assemble(
            UpdateProductVariantResponse response,
            boolean canonicalRead
    ) {
        if (response == null) {
            return null;
        }
        EntityModel<UpdateProductVariantResponse> model = EntityModel.of(response);
        String workflowId = response.workflowId();
        if (workflowId != null && !workflowId.isBlank()) {
            Link statusLink = SellerWorkflowApiLinks.getUpdateProductVariant(workflowId);
            if (canonicalRead) {
                model.add(statusLink.withSelfRel());
            } else {
                model.add(statusLink);
            }
        }
        String productId = response.productId();
        if (productId != null && !productId.isBlank()) {
            Link productLink = SellerProductApiLinks.getProduct(productId);
            model.add(productLink);
            String variantId = response.variantId();
            if (variantId != null && !variantId.isBlank()) {
                Link variantLink = SellerProductApiLinks.getVariant(productId, variantId);
                model.add(variantLink);
            }
        }
        return model;
    }
}
