package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.ProductMediaUploadResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerDiscoveryApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerProductApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class ProductMediaUploadModelAssembler
        implements RepresentationModelAssembler<ProductMediaUploadResponse, EntityModel<ProductMediaUploadResponse>> {

    @Override
    public EntityModel<ProductMediaUploadResponse> toModel(ProductMediaUploadResponse response) {
        if (response == null) {
            return null;
        }
        EntityModel<ProductMediaUploadResponse> model = EntityModel.of(response);
        model.add(SellerProductApiLinks.createStagedMediaUpload());
        model.add(SellerDiscoveryApiLinks.catalogRoot());
        return model;
    }
}
