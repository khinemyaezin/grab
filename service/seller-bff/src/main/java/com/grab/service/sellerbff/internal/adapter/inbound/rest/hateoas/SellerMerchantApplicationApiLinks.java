package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantApplicationController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerMerchantApplicationApiLinks {

    private SellerMerchantApplicationApiLinks() {
    }

    public static Link getMerchantOnboarding() {
        return linkTo(methodOn(SellerOnboardingRootController.class).root())
                .withRel("get-merchant-onboarding");
    }

    public static Link getApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).getApplication())
                .withRel("get-application");
    }

    public static Link submitApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).submitApplication(null, null))
                .withRel("submit-application");
    }

    public static Link getB2CApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).getB2CApplication(null))
                .withRel("get-b2c-application");
    }

    public static Link createB2CApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).createB2CApplication(null, null))
                .withRel("create-b2c-application");
    }

    public static Link getC2CApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).getC2CApplication(null))
                .withRel("get-c2c-application");
    }

    public static Link createC2CApplication() {
        return linkTo(methodOn(SellerMerchantApplicationController.class).createC2CApplication(null, null))
                .withRel("create-c2c-application");
    }
}
