package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CreateSellableProductResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerWorkflowApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class CreateSellableProductModelAssembler
        implements RepresentationModelAssembler<CreateSellableProductResponse, EntityModel<CreateSellableProductResponse>> {

    @Override
    public EntityModel<CreateSellableProductResponse> toModel(CreateSellableProductResponse response) {
        return assemble(response, true);
    }

    public EntityModel<CreateSellableProductResponse> toCommandModel(CreateSellableProductResponse response) {
        return assemble(response, false);
    }

    private EntityModel<CreateSellableProductResponse> assemble(
            CreateSellableProductResponse response,
            boolean canonicalRead
    ) {
        if (response == null) {
            return null;
        }
        EntityModel<CreateSellableProductResponse> model = EntityModel.of(response);
        String workflowId = response.workflowId();
        if (workflowId != null && !workflowId.isBlank()) {
            Link statusLink = SellerWorkflowApiLinks.getCreateSellableProduct(workflowId);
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
