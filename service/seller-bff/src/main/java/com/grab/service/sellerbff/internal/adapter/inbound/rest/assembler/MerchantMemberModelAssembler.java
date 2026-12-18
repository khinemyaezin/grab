package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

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
        if (member.merchantId() != null && member.memberId() != null) {
            model.add(SellerMerchantMemberApiLinks.getMember(member.merchantId(), member.memberId()).withSelfRel());
            boolean isInvited = "INVITED".equalsIgnoreCase(member.status());
            if (isInvited) {
                model.add(SellerMerchantMemberApiLinks.removeMember(member.merchantId(), member.memberId()));
            }
            boolean isActive = "ACTIVE".equalsIgnoreCase(member.status());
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
        Link self = SellerMerchantMemberApiLinks.listMembers(merchantId).expand().withSelfRel();
        CollectionModel<EntityModel<MerchantMemberResponse>> model = CollectionModel.of(items, self);
        model.add(SellerMerchantMemberApiLinks.createMerchantAccessInvitation(merchantId));
        return model;
    }
}
