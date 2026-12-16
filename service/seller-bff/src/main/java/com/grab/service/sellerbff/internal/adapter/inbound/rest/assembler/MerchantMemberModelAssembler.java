package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantMemberApiLinks;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MerchantMemberModelAssembler implements RepresentationModelAssembler<MerchantMemberResponse, EntityModel<MerchantMemberResponse>> {

    @Override
    public EntityModel<MerchantMemberResponse> toModel(MerchantMemberResponse member) {
        if (member == null) {
            return null;
        }
        EntityModel<MerchantMemberResponse> model = EntityModel.of(member);
        if (member.merchantId() != null) {
            model.add(SellerMerchantMemberApiLinks.listMembers(member.merchantId()));
            boolean isInvited = "INVITED".equalsIgnoreCase(member.status()) && member.memberId() != null;
            if (isInvited) {
                model.add(SellerMerchantMemberApiLinks.acceptInvitation(member.merchantId(), member.memberId()));
                model.add(SellerMerchantMemberApiLinks.removeMember(member.merchantId(), member.memberId()));
            }
            boolean isActive = "ACTIVE".equalsIgnoreCase(member.status()) && member.memberId() != null;
            if (isActive) {
                model.add(SellerMerchantMemberApiLinks.updateRole(member.merchantId(), member.memberId()));
                model.add(SellerMerchantMemberApiLinks.removeMember(member.merchantId(), member.memberId()));
            }
        }
        return model;
    }

    public CollectionModel<EntityModel<MerchantMemberResponse>> listMembersModel(List<MerchantMemberResponse> responses, String merchantId) {
        List<EntityModel<MerchantMemberResponse>> items = responses.stream()
                .map(this::toModel)
                .toList();
        Link collection = SellerMerchantMemberApiLinks.listMembers(merchantId).expand();
        CollectionModel<EntityModel<MerchantMemberResponse>> model = CollectionModel.of(items, collection.withSelfRel(), collection);
        model.add(SellerMerchantMemberApiLinks.inviteMember(merchantId));
        return model;
    }

    public EntityModel<MerchantInvitationResponse> toInvitationModel(MerchantInvitationResponse invitation) {
        if (invitation == null) {
            return null;
        }
        EntityModel<MerchantInvitationResponse> model = EntityModel.of(invitation);
        boolean isInvited = "INVITED".equalsIgnoreCase(invitation.status());
        if (isInvited && invitation.merchantId() != null && invitation.memberId() != null) {
            model.add(SellerMerchantMemberApiLinks.acceptInvitation(invitation.merchantId(), invitation.memberId()));
        }
        return model;
    }

    public CollectionModel<EntityModel<MerchantInvitationResponse>> listMyInvitationsModel(
            List<MerchantInvitationResponse> invitations
    ) {
        List<EntityModel<MerchantInvitationResponse>> items = invitations.stream()
                .map(this::toInvitationModel)
                .toList();
        Link collection = SellerMerchantMemberApiLinks.listMyInvitations().expand();
        CollectionModel<EntityModel<MerchantInvitationResponse>> model = CollectionModel.of(
                items,
                collection.withSelfRel(),
                collection
        );
        model.add(SellerMerchantMemberApiLinks.acceptInvitationByToken());
        return model;
    }
}
