package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantAdminController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerMerchantApiLinks {

    private SellerMerchantApiLinks() {
    }

    public static Link updateMerchant(String merchantId) {
        return linkTo(methodOn(SellerMerchantController.class).updateMerchant(merchantId, null, null))
                .withRel("update-merchant");
    }

    public static Link getMerchant(String merchantId) {
        return linkTo(methodOn(SellerMerchantController.class).getMerchant(merchantId, null))
                .withRel("get-merchant");
    }

    public static Link reviewQueue(String status) {
        return linkTo(methodOn(SellerMerchantAdminController.class).reviewQueue(status))
                .withRel("list-merchant-review-queue");
    }
}
