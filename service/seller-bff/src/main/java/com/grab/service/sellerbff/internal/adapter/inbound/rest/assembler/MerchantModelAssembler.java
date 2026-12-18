package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantApplicationApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantMemberApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantRoleApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerStorefrontApiLinks;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.Link;
import org.springframework.hateoas.server.RepresentationModelAssembler;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class MerchantModelAssembler implements RepresentationModelAssembler<MerchantResponse, EntityModel<MerchantResponse>> {

    @Override
    public EntityModel<MerchantResponse> toModel(MerchantResponse merchant) {
        return assemble(merchant, true);
    }

    public EntityModel<MerchantResponse> toCommandModel(MerchantResponse merchant) {
        return assemble(merchant, false);
    }

    public EntityModel<MerchantResponse> toOnboardingCommandModel(MerchantResponse merchant) {
        if (merchant == null) {
            return null;
        }
        EntityModel<MerchantResponse> model = EntityModel.of(merchant);
        if (merchant.merchantId() != null) {
            if (isEditableApplication(merchant.status())) {
                model.add(SellerMerchantApiLinks.updateMerchant(merchant.merchantId()));
                model.add(SellerMerchantApplicationApiLinks.submitApplication());
            } else {
                model.add(SellerMerchantApiLinks.getMerchant(merchant.merchantId()));
            }
        }
        return model;
    }

    private EntityModel<MerchantResponse> assemble(MerchantResponse merchant, boolean canonicalRead) {
        if (merchant == null) {
            return null;
        }
        EntityModel<MerchantResponse> model = EntityModel.of(merchant);
        if (merchant.merchantId() != null) {
            Link retrieval = SellerMerchantApiLinks.getMerchant(merchant.merchantId());
            model.add(canonicalRead ? retrieval.withSelfRel() : retrieval);
            if (isEditableApplication(merchant.status())) {
                model.add(SellerMerchantApiLinks.updateMerchant(merchant.merchantId()));
                model.add(SellerMerchantApplicationApiLinks.submitApplication());
            }
            if (isActiveMerchant(merchant)) {
                model.add(SellerStorefrontApiLinks.listStorefronts(merchant.merchantId()));
                model.add(SellerStorefrontApiLinks.createStorefront(merchant.merchantId()));
                model.add(SellerStorefrontApiLinks.getStorefront(merchant.merchantId(), null));
            }
            if (isActiveThirdPartyMerchant(merchant)) {
                model.add(SellerMerchantMemberApiLinks.listMembers(merchant.merchantId()));
                model.add(SellerMerchantRoleApiLinks.listRoles(merchant.merchantId()));
            }
        }
        return model;
    }

    private boolean isActiveMerchant(MerchantResponse merchant) {
        return "ACTIVE".equalsIgnoreCase(merchant.status());
    }

    private boolean isActiveThirdPartyMerchant(MerchantResponse merchant) {
        return isActiveMerchant(merchant) && "THIRD_PARTY".equalsIgnoreCase(merchant.businessType());
    }

    private boolean isEditableApplication(String status) {
        if (status == null) {
            return false;
        }
        return "DRAFT".equalsIgnoreCase(status) || "CHANGES_REQUESTED".equalsIgnoreCase(status);
    }

    public CollectionModel<EntityModel<MerchantResponse>> reviewQueueModel(List<MerchantResponse> responses, String status) {
        List<EntityModel<MerchantResponse>> items = responses.stream()
                .map(this::toModel)
                .toList();
        Link collection = SellerMerchantApiLinks.reviewQueue(status).expand();
        return CollectionModel.of(items, collection.withSelfRel(), collection);
    }
}
