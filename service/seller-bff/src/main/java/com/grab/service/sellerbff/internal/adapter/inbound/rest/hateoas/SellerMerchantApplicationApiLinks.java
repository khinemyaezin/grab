package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantApplicationController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerMerchantApplicationApiLinks {

    private SellerMerchantApplicationApiLinks() {
    }

    public static Link getApplication(String applicationId) {
        return linkTo(methodOn(SellerMerchantApplicationController.class).getApplication(applicationId))
                .withRel("get-merchant-application");
    }

    public static Link getC2CApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).getC2CApplication(null))
                .withRel("get-c2c-application");
    }

    public static Link submitApplication(String applicationId) {
        return linkTo(methodOn(SellerMerchantApplicationController.class).submitApplication(applicationId, null))
                .withRel("submit-merchant-application");
    }

    public static Link getBusinessApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).getBusinessApplication(null))
                .withRel("get-business-merchant-application");
    }

    public static Link startApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).startApplication(null, null))
                .withRel("create-merchant-application");
    }

    public static Link startC2CApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).startC2CApplication(null, null))
                .withRel("create-c2c-application");
    }

    public static Link startBusinessApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).startBusinessApplication(null, null))
                .withRel("create-business-merchant-application");
    }
}
