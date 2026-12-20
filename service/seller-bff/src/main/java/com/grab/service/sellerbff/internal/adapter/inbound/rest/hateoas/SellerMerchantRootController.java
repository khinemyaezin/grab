package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/merchants")
public class SellerMerchantRootController {

    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> root() {
        RepresentationModel<?> model = new RepresentationModel<>();
        model.add(SellerDiscoveryApiLinks.merchantRoot().withSelfRel());

        model.add(SellerMerchantApplicationApiLinks.getMerchantOnboarding());
        model.add(SellerMerchantApiLinks.getMerchant(null));
        model.add(SellerMerchantMemberApiLinks.getMember(null, null));

        return ResponseEntity.ok(model);
    }
}
