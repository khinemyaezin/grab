package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantRoleApiLinks;
import org.springframework.data.domain.Page;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.IanaLinkRelations;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.PagedModel;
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
                Link updateLink = SellerMerchantRoleApiLinks.updateRole(merchantId, role.code());
                Link removeLink = SellerMerchantRoleApiLinks.removeRole(merchantId, role.code());
                model.add(updateLink);
                model.add(removeLink);
            }
        }
        return model;
    }

    public PagedModel<EntityModel<RoleResponse>> listRolesModel(
            Page<RoleResponse> roles,
            String merchantId,
            String name,
            int page,
            int size
    ) {
        List<EntityModel<RoleResponse>> items = roles.getContent().stream()
                .map(role -> toRoleModel(role, merchantId))
                .toList();
        PagedModel.PageMetadata metadata = new PagedModel.PageMetadata(
                size,
                page,
                roles.getTotalElements()
        );
        String linkName = (name == null || name.isBlank()) ? null : name.trim();
        PagedModel<EntityModel<RoleResponse>> model = PagedModel.of(items, metadata);
        Link self = SellerMerchantRoleApiLinks.listRoles(merchantId, linkName, page, size)
                .expand()
                .withSelfRel();
        model.add(self);
        model.add(SellerMerchantRoleApiLinks.listRoles(merchantId));
        model.add(SellerMerchantRoleApiLinks.createRole(merchantId));
        model.add(SellerMerchantRoleApiLinks.listAssignableAuthorities(merchantId));
        if (roles.hasPrevious()) {
            Link prev = SellerMerchantRoleApiLinks.listRoles(merchantId, linkName, page - 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.PREV);
            model.add(prev);
        }
        if (roles.hasNext()) {
            Link next = SellerMerchantRoleApiLinks.listRoles(merchantId, linkName, page + 1, size)
                    .expand()
                    .withRel(IanaLinkRelations.NEXT);
            model.add(next);
        }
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
