package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerWorkflowController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerWorkflowApiLinks {

    private SellerWorkflowApiLinks() {
    }

    public static Link createSellableProduct() {
        return linkTo(methodOn(SellerWorkflowController.class).createSellableProduct(null, null))
                .withRel("create-sellable-product");
    }

    public static Link getCreateSellableProduct(String workflowId) {
        return linkTo(methodOn(SellerWorkflowController.class).getCreateSellableProduct(workflowId, null))
                .withRel("get-create-sellable-product");
    }

    public static Link updateSellableProduct() {
        return linkTo(methodOn(SellerWorkflowController.class).updateSellableProduct(null, null))
                .withRel("update-sellable-product");
    }

    public static Link getUpdateSellableProduct(String workflowId) {
        return linkTo(methodOn(SellerWorkflowController.class).getUpdateSellableProduct(workflowId, null))
                .withRel("get-update-sellable-product");
    }

    public static Link updateProductVariant() {
        return linkTo(methodOn(SellerWorkflowController.class).updateProductVariant(null, null))
                .withRel("update-product-variant");
    }

    public static Link getUpdateProductVariant(String workflowId) {
        return linkTo(methodOn(SellerWorkflowController.class).getUpdateProductVariant(workflowId, null))
                .withRel("get-update-product-variant");
    }
}
