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
        return linkTo(methodOn(SellerMerchantRoleController.class).listRoles(merchantId, name, page, size, null))
                .withRel("list-merchant-roles");
    }

    public static Link createRole(String merchantId) {
        return linkTo(methodOn(SellerMerchantRoleController.class).createRole(merchantId, null, null))
                .withRel("create-merchant-role");
    }

    public static Link listAssignableAuthorities(String merchantId) {
        return linkTo(methodOn(SellerMerchantRoleController.class).listAssignableAuthorities(merchantId))
                .withRel("list-assignable-merchant-authorities");
    }

    public static Link updateRole(String merchantId, String roleCode) {
        SellerMerchantRoleController controller = methodOn(SellerMerchantRoleController.class);
        return linkTo(controller.updateRole(merchantId, roleCode, null, null))
                .withRel("update-merchant-role");
    }

    public static Link removeRole(String merchantId, String roleCode) {
        SellerMerchantRoleController controller = methodOn(SellerMerchantRoleController.class);
        return linkTo(controller.removeRole(merchantId, roleCode, null))
                .withRel("remove-merchant-role");
    }
}
