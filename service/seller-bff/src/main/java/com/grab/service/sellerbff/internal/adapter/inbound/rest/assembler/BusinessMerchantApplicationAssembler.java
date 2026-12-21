package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetBusinessMerchantApplicationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantApplicationApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class BusinessMerchantApplicationAssembler
        implements RepresentationModelAssembler<GetBusinessMerchantApplicationResponse, EntityModel<GetBusinessMerchantApplicationResponse>> {

    @Override
    public EntityModel<GetBusinessMerchantApplicationResponse> toModel(GetBusinessMerchantApplicationResponse entity) {
        if (entity == null) {
            return null;
        }

        EntityModel<GetBusinessMerchantApplicationResponse> model = EntityModel.of(
                entity,
                SellerMerchantApplicationApiLinks.getB2CApplication().withSelfRel()
        );

        if (isEditableStatus(entity.status()) && entity.merchantId() != null) {
            if (entity.completedBasicInfo()) {
                model.add(SellerMerchantApiLinks.updateMerchant(entity.merchantId()));
            }
            if (entity.completedBasicInfo()
                    && entity.completedContactInfo()
                    && entity.completedBusinessRegistration()) {
                model.add(SellerMerchantApplicationApiLinks.submitApplication());
            }
        }

        if (isReapplicableStatus(entity.status())) {
            model.add(SellerMerchantApplicationApiLinks.createB2CApplication());
        }

        return model;
    }

    private static boolean isEditableStatus(String status) {
        return "DRAFT".equalsIgnoreCase(status) || "CHANGES_REQUESTED".equalsIgnoreCase(status);
    }

    private static boolean isReapplicableStatus(String status) {
        return "REJECTED".equalsIgnoreCase(status) || "CLOSED".equalsIgnoreCase(status);
    }
}
