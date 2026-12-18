package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerSessionApiLinks;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AccessInvitationModelAssembler
        implements RepresentationModelAssembler<MerchantInvitationResponse, EntityModel<MerchantInvitationResponse>> {

    @Override
    public EntityModel<MerchantInvitationResponse> toModel(MerchantInvitationResponse invitation) {
        if (invitation == null) {
            return null;
        }
        EntityModel<MerchantInvitationResponse> model = EntityModel.of(invitation);
        boolean isInvited = "INVITED".equalsIgnoreCase(invitation.status());
        if (isInvited && invitation.memberId() != null) {
            model.add(SellerSessionApiLinks.acceptAccessInvitation(invitation.memberId()));
        }
        return model;
    }

    public CollectionModel<EntityModel<MerchantInvitationResponse>> listAccessInvitationsModel(
            List<MerchantInvitationResponse> invitations
    ) {
        List<EntityModel<MerchantInvitationResponse>> items = invitations.stream()
                .map(this::toModel)
                .toList();
        Link self = SellerSessionApiLinks.listAccessInvitations().expand().withSelfRel();
        CollectionModel<EntityModel<MerchantInvitationResponse>> model = CollectionModel.of(items, self);
        model.add(SellerSessionApiLinks.acceptAccessInvitationByToken());
        return model;
    }
}
