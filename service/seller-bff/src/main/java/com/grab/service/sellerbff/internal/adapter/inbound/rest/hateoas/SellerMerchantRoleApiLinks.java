package com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.controller.SellerMerchantRoleController;
import org.springframework.hateoas.Link;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

public final class SellerMerchantRoleApiLinks {

    private SellerMerchantRoleApiLinks() {
    }

    public static Link listRoles(String merchantId) {
        return listRoles(merchantId, null, null, null);
    }

    public static Link listRoles(String merchantId, String name, Integer page, Integer size) {
        return linkTo(methodOn(SellerMerchantRoleController.class).listRoles(merchantId, name, page, size))
                .withRel("list-merchant-roles");
    }

    public static Link createRole(String merchantId) {
        return linkTo(methodOn(SellerMerchantRoleController.class).createRole(merchantId, null))
                .withRel("create-merchant-role");
    }

    public static Link listAssignableAuthorities(String merchantId) {
        return linkTo(methodOn(SellerMerchantRoleController.class).listAssignableAuthorities(merchantId))
                .withRel("list-assignable-merchant-authorities");
    }

    public static Link grantAuthority(String merchantId, String roleCode, String authorityCode) {
        return linkTo(methodOn(SellerMerchantRoleController.class)
                .grantAuthority(merchantId, roleCode, authorityCode))
                .withRel("grant-merchant-role-authority");
    }

    public static Link revokeAuthority(String merchantId, String roleCode, String authorityCode) {
        return linkTo(methodOn(SellerMerchantRoleController.class)
                .revokeAuthority(merchantId, roleCode, authorityCode))
                .withRel("revoke-merchant-role-authority");
    }
}
