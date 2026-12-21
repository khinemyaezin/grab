package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerStorefrontApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class StorefrontMediaUploadModelAssembler
        implements RepresentationModelAssembler<StorefrontMediaUploadResponse, EntityModel<StorefrontMediaUploadResponse>> {

    @Override
    public EntityModel<StorefrontMediaUploadResponse> toModel(StorefrontMediaUploadResponse response) {
        if (response == null) {
            return null;
        }
        return EntityModel.of(response);
    }

    public EntityModel<StorefrontMediaUploadResponse> toModel(
            StorefrontMediaUploadResponse response,
            String merchantId,
            String storefrontId
    ) {
        if (response == null) {
            return null;
        }
        EntityModel<StorefrontMediaUploadResponse> model = EntityModel.of(response);
        if (merchantId != null && storefrontId != null) {
            model.add(SellerStorefrontApiLinks.getStorefront(merchantId, storefrontId));
            model.add(SellerStorefrontApiLinks.updateStorefront(merchantId, storefrontId));
            model.add(SellerStorefrontApiLinks.createMediaUpload(merchantId, storefrontId));
        }
        return model;
    }
}
