package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetBusinessMerchantApplicationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.hateoas.EntityModel;

import static org.assertj.core.api.Assertions.assertThat;

class BusinessMerchantApplicationAssemblerTest {

    private final BusinessMerchantApplicationAssembler assembler = new BusinessMerchantApplicationAssembler();

    @Test
    void toModel_emitsUpdateAndSubmitOnlyForEditableStatusesWhenComplete() {
        GetBusinessMerchantApplicationResponse draftComplete = new GetBusinessMerchantApplicationResponse(
                "mer-1", "user-1", "THIRD_PARTY", "DRAFT", "SG",
                "Urban Wear Pte Ltd", "Urban Wear", "owner@urban.test", "+6591234567",
                "SG", "UEN-123", null,
                true, true, true
        );

        EntityModel<GetBusinessMerchantApplicationResponse> draftModel = assembler.toModel(draftComplete);
        assertThat(draftModel.hasLink("self")).isTrue();
        assertThat(draftModel.hasLink("get-merchant-application")).isTrue();
        assertThat(draftModel.hasLink("update-merchant-profile")).isTrue();
        assertThat(draftModel.hasLink("submit-merchant-application")).isTrue();

        GetBusinessMerchantApplicationResponse pendingReview = new GetBusinessMerchantApplicationResponse(
                "mer-1", "user-1", "THIRD_PARTY", "PENDING_REVIEW", "SG",
                "Urban Wear Pte Ltd", "Urban Wear", "owner@urban.test", "+6591234567",
                "SG", "UEN-123", null,
                true, true, true
        );

        EntityModel<GetBusinessMerchantApplicationResponse> pendingModel = assembler.toModel(pendingReview);
        assertThat(pendingModel.hasLink("self")).isTrue();
        assertThat(pendingModel.hasLink("get-merchant-application")).isTrue();
        assertThat(pendingModel.hasLink("update-merchant-profile")).isFalse();
        assertThat(pendingModel.hasLink("submit-merchant-application")).isFalse();
    }
}
