package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariantPriceSetLinkResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerPricingApiLinks;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class VariantPriceSetLinkModelAssembler
        implements RepresentationModelAssembler<VariantPriceSetLinkResponse, EntityModel<VariantPriceSetLinkResponse>> {

    @Override
    public EntityModel<VariantPriceSetLinkResponse> toModel(VariantPriceSetLinkResponse link) {
        if (link == null) {
            return null;
        }
        EntityModel<VariantPriceSetLinkResponse> model = EntityModel.of(link);
        if (link.priceSetId() != null && !link.priceSetId().isBlank()) {
            model.add(SellerPricingApiLinks.getPriceSet(link.priceSetId()));
        }
        return model;
    }

    public CollectionModel<EntityModel<VariantPriceSetLinkResponse>> toCollectionModel(
            List<VariantPriceSetLinkResponse> links
    ) {
        List<EntityModel<VariantPriceSetLinkResponse>> items = links.stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(
                items,
                SellerPricingApiLinks.listVariantPriceLinks().withSelfRel(),
                SellerPricingApiLinks.listVariantPriceLinks()
        );
    }
}
