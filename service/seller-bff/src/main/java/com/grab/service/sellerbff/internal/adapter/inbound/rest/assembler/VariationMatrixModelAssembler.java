package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariationMatrixResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerDiscoveryApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerVariantOptionApiLinks;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
public class VariationMatrixModelAssembler
        implements RepresentationModelAssembler<VariationMatrixResponse, EntityModel<VariationMatrixResponse>> {

    @Override
    public EntityModel<VariationMatrixResponse> toModel(VariationMatrixResponse response) {
        if (response == null) {
            return null;
        }
        EntityModel<VariationMatrixResponse> model = EntityModel.of(response);
        model.add(SellerVariantOptionApiLinks.generateVariationMatrix());
        model.add(SellerDiscoveryApiLinks.catalogRoot());
        return model;
    }
}
