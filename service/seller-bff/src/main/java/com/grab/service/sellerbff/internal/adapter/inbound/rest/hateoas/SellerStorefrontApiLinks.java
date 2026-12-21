package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerStorefrontController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerStorefrontApiLinks {

    private SellerStorefrontApiLinks() {
    }

    public static Link getStorefront(String merchantId, String storefrontId) {
        return linkTo(methodOn(SellerStorefrontController.class).getStorefront(merchantId, storefrontId, null))
                .withRel("get-storefront");
    }

    public static Link listStorefronts(String merchantId) {
        return linkTo(methodOn(SellerStorefrontController.class).listStorefronts(merchantId, null))
                .withRel("list-storefronts");
    }

    public static Link createStorefront(String merchantId) {
        return linkTo(methodOn(SellerStorefrontController.class).createStorefront(merchantId, null, null))
                .withRel("create-storefront");
    }

    public static Link updateStorefront(String merchantId, String storefrontId) {
        return linkTo(methodOn(SellerStorefrontController.class).updateStorefront(merchantId, storefrontId, null, null))
                .withRel("update-storefront");
    }

    public static Link createMediaUpload(String merchantId, String storefrontId) {
        return linkTo(methodOn(SellerStorefrontController.class).createMediaUpload(merchantId, storefrontId, null, null))
                .withRel("create-storefront-media-upload");
    }

    public static Link activateStorefront(String merchantId, String storefrontId) {
        return linkTo(methodOn(SellerStorefrontController.class).activateStorefront(merchantId, storefrontId, null))
                .withRel("activate-storefront");
    }

    public static Link suspendStorefront(String merchantId, String storefrontId) {
        return linkTo(methodOn(SellerStorefrontController.class).suspendStorefront(merchantId, storefrontId, null, null))
                .withRel("suspend-storefront");
    }

    public static Link reactivateStorefront(String merchantId, String storefrontId) {
        return linkTo(methodOn(SellerStorefrontController.class).reactivateStorefront(merchantId, storefrontId, null))
                .withRel("reactivate-storefront");
    }

    public static Link closeStorefront(String merchantId, String storefrontId) {
        return linkTo(methodOn(SellerStorefrontController.class).closeStorefront(merchantId, storefrontId, null, null))
                .withRel("close-storefront");
    }
}
