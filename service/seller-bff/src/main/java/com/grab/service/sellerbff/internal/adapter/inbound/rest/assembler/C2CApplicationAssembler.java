package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetC2CApplicationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantApplicationApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class C2CApplicationAssembler
        implements RepresentationModelAssembler<GetC2CApplicationResponse, EntityModel<GetC2CApplicationResponse>> {

    @Override
    public EntityModel<GetC2CApplicationResponse> toModel(GetC2CApplicationResponse entity) {
        if (entity == null) {
            return null;
        }

        EntityModel<GetC2CApplicationResponse> model = EntityModel.of(
                entity,
                SellerMerchantApplicationApiLinks.getC2CApplication().withSelfRel()
        );

        if (isEditableStatus(entity.status()) && entity.merchantId() != null) {
            if (entity.completedBasicInfo()) {
                model.add(SellerMerchantApiLinks.updateMerchant(entity.merchantId()));
            }
            if (entity.completedBasicInfo()
                    && entity.completedContactInfo()
                    && entity.completedAddressInfo()) {
                model.add(SellerMerchantApplicationApiLinks.submitApplication());
            }
        }

        if (isReapplicableStatus(entity.status())) {
            model.add(SellerMerchantApplicationApiLinks.createC2CApplication());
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
