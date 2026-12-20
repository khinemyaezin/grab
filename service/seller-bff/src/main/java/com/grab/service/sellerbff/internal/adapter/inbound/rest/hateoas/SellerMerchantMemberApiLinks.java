package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantAccessInvitationController;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantMemberController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerMerchantMemberApiLinks {

    private SellerMerchantMemberApiLinks() {
    }

    public static Link listMembers(String merchantId) {
        return linkTo(methodOn(SellerMerchantMemberController.class).listMembers(merchantId))
                .withRel("list-merchant-members");
    }

    public static Link getMember(String merchantId, String memberId) {
        return linkTo(methodOn(SellerMerchantMemberController.class).getMember(merchantId, memberId))
                .withRel("get-merchant-member");
    }

    public static Link updateRole(String merchantId, String memberId) {
        return linkTo(methodOn(SellerMerchantMemberController.class).updateRole(merchantId, memberId, null, null))
                .withRel("update-merchant-member-role");
    }

    public static Link removeMember(String merchantId, String memberId) {
        return linkTo(methodOn(SellerMerchantMemberController.class).removeMember(merchantId, memberId, null))
                .withRel("remove-merchant-member");
    }

    public static Link createMerchantAccessInvitation(String merchantId) {
        return linkTo(methodOn(SellerMerchantAccessInvitationController.class)
                .createMerchantAccessInvitation(merchantId, null, null))
                .withRel("create-merchant-access-invitation");
    }
}
