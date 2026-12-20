package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.UpdateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerWorkflowApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class UpdateSellableProductModelAssembler
        implements RepresentationModelAssembler<UpdateSellableProductResponse, EntityModel<UpdateSellableProductResponse>> {

    @Override
    public EntityModel<UpdateSellableProductResponse> toModel(UpdateSellableProductResponse response) {
        return assemble(response, true);
    }

    public EntityModel<UpdateSellableProductResponse> toCommandModel(UpdateSellableProductResponse response) {
        return assemble(response, false);
    }

    private EntityModel<UpdateSellableProductResponse> assemble(
            UpdateSellableProductResponse response,
            boolean canonicalRead
    ) {
        if (response == null) {
            return null;
        }
        EntityModel<UpdateSellableProductResponse> model = EntityModel.of(response);
        String workflowId = response.workflowId();
        if (workflowId != null && !workflowId.isBlank()) {
            Link statusLink = SellerWorkflowApiLinks.getUpdateSellableProduct(workflowId);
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
        }
        return model;
    }
}
