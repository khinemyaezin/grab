package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantRoleApiLinks;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SellerMerchantRoleModelAssembler {

    public EntityModel<RoleResponse> toRoleModel(RoleResponse role, String merchantId) {
        if (role == null) {
            return null;
        }
        EntityModel<RoleResponse> model = EntityModel.of(role);
        if (merchantId != null) {
            model.add(SellerMerchantRoleApiLinks.listRoles(merchantId));
            boolean isSystemRole = "SYSTEM".equalsIgnoreCase(role.kind());
            if (!isSystemRole && role.code() != null) {
                model.add(SellerMerchantRoleApiLinks.grantAuthority(merchantId, role.code(), null));
                model.add(SellerMerchantRoleApiLinks.revokeAuthority(merchantId, role.code(), null));
            }
        }
        return model;
    }

    public CollectionModel<EntityModel<RoleResponse>> listRolesModel(List<RoleResponse> roles, String merchantId) {
        List<EntityModel<RoleResponse>> items = roles.stream()
                .map(role -> toRoleModel(role, merchantId))
                .toList();
        Link collection = SellerMerchantRoleApiLinks.listRoles(merchantId).expand();
        CollectionModel<EntityModel<RoleResponse>> model = CollectionModel.of(items, collection.withSelfRel(), collection);
        model.add(SellerMerchantRoleApiLinks.createRole(merchantId));
        model.add(SellerMerchantRoleApiLinks.listAssignableAuthorities(merchantId));
        return model;
    }

    public CollectionModel<EntityModel<SellerAuthorityOptionResponse>> listAssignableAuthoritiesModel(
            List<SellerAuthorityOptionResponse> authorities,
            String merchantId
    ) {
        List<EntityModel<SellerAuthorityOptionResponse>> items = authorities.stream()
                .map(EntityModel::of)
                .toList();
        Link collection = SellerMerchantRoleApiLinks.listAssignableAuthorities(merchantId).expand();
        return CollectionModel.of(items, collection.withSelfRel(), collection);
    }
}
