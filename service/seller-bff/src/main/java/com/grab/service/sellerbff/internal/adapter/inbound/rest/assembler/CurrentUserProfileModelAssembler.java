package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerAuthApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerSessionApiLinks;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class CurrentUserProfileModelAssembler
        implements RepresentationModelAssembler<CurrentUserProfileResponse, EntityModel<CurrentUserProfileResponse>> {

    private final SellerAuthApiLinks authLinks;

    @Override
    public EntityModel<CurrentUserProfileResponse> toModel(CurrentUserProfileResponse response) {
        if (response == null) {
            return null;
        }
        EntityModel<CurrentUserProfileResponse> model = EntityModel.of(response);
        model.add(SellerSessionApiLinks.getSession().withSelfRel());
        model.add(authLinks.logout());
        model.add(SellerSessionApiLinks.listAccessAssignments());
        model.add(SellerSessionApiLinks.listAccessInvitations());
        return model;
    }
}
