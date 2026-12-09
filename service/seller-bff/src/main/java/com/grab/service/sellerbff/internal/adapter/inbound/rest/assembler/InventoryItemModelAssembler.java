package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.InventoryItemResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerInventoryApiLinks;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class InventoryItemModelAssembler
        implements RepresentationModelAssembler<InventoryItemResponse, EntityModel<InventoryItemResponse>> {

    @Override
    public EntityModel<InventoryItemResponse> toModel(InventoryItemResponse item) {
        return assemble(item, true);
    }

    public EntityModel<InventoryItemResponse> toCommandModel(InventoryItemResponse item) {
        return assemble(item, false);
    }

    public PagedModel<EntityModel<InventoryItemResponse>> toPageModel(
            Page<InventoryItemResponse> itemsPage,
            String sku,
            String locationId,
            String status,
            String variantId,
            int page,
            int size
    ) {
        List<EntityModel<InventoryItemResponse>> items = itemsPage.getContent().stream()
                .map(this::toModel)
                .toList();
        PagedModel.PageMetadata metadata = new PagedModel.PageMetadata(
                size,
                page,
                itemsPage.getTotalElements()
        );
        PagedModel<EntityModel<InventoryItemResponse>> model = PagedModel.of(items, metadata);
        Link selfLink = SellerInventoryApiLinks.searchItems(sku, locationId, status, variantId, page, size)
                .expand()
                .withSelfRel();
        model.add(selfLink);
        model.add(SellerInventoryApiLinks.searchItems(null, null, null, null, null, null));
        model.add(SellerInventoryApiLinks.createItem());
        if (itemsPage.hasPrevious()) {
            Link prevLink = SellerInventoryApiLinks.searchItems(sku, locationId, status, variantId, page - 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.PREV);
            model.add(prevLink);
        }
        if (itemsPage.hasNext()) {
            Link nextLink = SellerInventoryApiLinks.searchItems(sku, locationId, status, variantId, page + 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.NEXT);
            model.add(nextLink);
        }
        return model;
    }

    private EntityModel<InventoryItemResponse> assemble(InventoryItemResponse item, boolean canonicalRead) {
        if (item == null) {
            return null;
        }
        EntityModel<InventoryItemResponse> model = EntityModel.of(item);
        if (item.id() != null) {
            Link retrieval = SellerInventoryApiLinks.getItem(item.id());
            model.add(canonicalRead ? retrieval.withSelfRel() : retrieval);
            model.add(SellerInventoryApiLinks.getLatestMovement(item.id()));
        }
        return model;
    }
}
