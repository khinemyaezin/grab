package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.FacilityLocationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerFacilityApiLinks;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FacilityLocationModelAssembler
        implements RepresentationModelAssembler<FacilityLocationResponse, EntityModel<FacilityLocationResponse>> {

    @Override
    public EntityModel<FacilityLocationResponse> toModel(FacilityLocationResponse location) {
        return assemble(location, true);
    }

    public EntityModel<FacilityLocationResponse> toCommandModel(FacilityLocationResponse location) {
        return assemble(location, false);
    }

    public PagedModel<EntityModel<FacilityLocationResponse>> toPageModel(
            Page<FacilityLocationResponse> locations,
            String query,
            String type,
            Boolean active,
            int page,
            int size
    ) {
        List<EntityModel<FacilityLocationResponse>> items = locations.getContent().stream()
                .map(this::toModel)
                .toList();
        PagedModel.PageMetadata metadata = new PagedModel.PageMetadata(
                size,
                page,
                locations.getTotalElements()
        );
        PagedModel<EntityModel<FacilityLocationResponse>> model = PagedModel.of(items, metadata);
        Link selfLink = SellerFacilityApiLinks.searchLocations(query, type, active, page, size)
                .expand()
                .withSelfRel();
        model.add(selfLink);
        model.add(SellerFacilityApiLinks.searchLocations(null, null, null, null, null));
        model.add(SellerFacilityApiLinks.createLocation());
        if (locations.hasPrevious()) {
            Link prevLink = SellerFacilityApiLinks.searchLocations(query, type, active, page - 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.PREV);
            model.add(prevLink);
        }
        if (locations.hasNext()) {
            Link nextLink = SellerFacilityApiLinks.searchLocations(query, type, active, page + 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.NEXT);
            model.add(nextLink);
        }
        return model;
    }

    private EntityModel<FacilityLocationResponse> assemble(FacilityLocationResponse location, boolean canonicalRead) {
        if (location == null) {
            return null;
        }
        EntityModel<FacilityLocationResponse> model = EntityModel.of(location);
        if (location.id() != null) {
            Link retrieval = SellerFacilityApiLinks.getLocation(location.id());
            model.add(canonicalRead ? retrieval.withSelfRel() : retrieval);
            model.add(SellerFacilityApiLinks.activateLocation(location.id()));
            model.add(SellerFacilityApiLinks.deactivateLocation(location.id()));
            model.add(SellerFacilityApiLinks.deleteLocation(location.id()));
        }
        return model;
    }
}
