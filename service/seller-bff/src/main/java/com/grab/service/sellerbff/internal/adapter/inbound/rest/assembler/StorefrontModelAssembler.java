package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.StorefrontResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerStorefrontApiLinks;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class StorefrontModelAssembler
        implements RepresentationModelAssembler<StorefrontResponse, EntityModel<StorefrontResponse>> {

    @Override
    public EntityModel<StorefrontResponse> toModel(StorefrontResponse storefront) {
        return assemble(storefront, true, true);
    }

    public EntityModel<StorefrontResponse> toModel(StorefrontResponse storefront, boolean canWrite) {
        return assemble(storefront, true, canWrite);
    }

    public EntityModel<StorefrontResponse> toCommandModel(StorefrontResponse storefront, boolean canWrite) {
        return assemble(storefront, false, canWrite);
    }

    private EntityModel<StorefrontResponse> assemble(
            StorefrontResponse storefront,
            boolean canonicalRead,
            boolean canWrite
    ) {
        if (storefront == null) {
            return null;
        }
        EntityModel<StorefrontResponse> model = EntityModel.of(storefront);
        String merchantId = storefront.merchantId();
        String storefrontId = storefront.storefrontId();
        if (merchantId == null || storefrontId == null) {
            return model;
        }
        Link retrieval = SellerStorefrontApiLinks.getStorefront(merchantId, storefrontId);
        model.add(canonicalRead ? retrieval.withSelfRel() : retrieval);
        model.add(SellerStorefrontApiLinks.listStorefronts(merchantId));
        if (!canWrite) {
            return model;
        }
        model.add(SellerStorefrontApiLinks.createStorefront(merchantId));
        String status = storefront.status();
        if ("CLOSED".equalsIgnoreCase(status)) {
            return model;
        }
        model.add(SellerStorefrontApiLinks.updateStorefront(merchantId, storefrontId));
        model.add(SellerStorefrontApiLinks.createMediaUpload(merchantId, storefrontId));
        if ("DRAFT".equalsIgnoreCase(status)) {
            model.add(SellerStorefrontApiLinks.activateStorefront(merchantId, storefrontId));
        } else if ("ACTIVE".equalsIgnoreCase(status)) {
            model.add(SellerStorefrontApiLinks.suspendStorefront(merchantId, storefrontId));
            model.add(SellerStorefrontApiLinks.closeStorefront(merchantId, storefrontId));
        } else if ("SUSPENDED".equalsIgnoreCase(status)) {
            model.add(SellerStorefrontApiLinks.reactivateStorefront(merchantId, storefrontId));
            model.add(SellerStorefrontApiLinks.closeStorefront(merchantId, storefrontId));
        }
        return model;
    }

    public CollectionModel<EntityModel<StorefrontResponse>> listStorefrontsModel(
            List<StorefrontResponse> responses,
            String merchantId,
            boolean canWrite
    ) {
        List<EntityModel<StorefrontResponse>> items = responses.stream()
                .map(item -> toModel(item, canWrite))
                .toList();
        Link collection = SellerStorefrontApiLinks.listStorefronts(merchantId).expand();
        CollectionModel<EntityModel<StorefrontResponse>> model = CollectionModel.of(
                items,
                collection.withSelfRel(),
                collection
        );
        if (canWrite) {
            model.add(SellerStorefrontApiLinks.createStorefront(merchantId));
        }
        return model;
    }
}
