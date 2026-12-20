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
        assertThat(draftModel.getRequiredLink("self").getHref()).endsWith("/api/v1/onboarding/applications/b2c");
        assertThat(draftModel.hasLink("update-merchant")).isTrue();
        assertThat(draftModel.getRequiredLink("update-merchant").getHref()).endsWith("/api/v1/merchants/mer-1");
        assertThat(draftModel.hasLink("submit-application")).isTrue();
        assertThat(draftModel.getRequiredLink("submit-application").getHref()).endsWith("/api/v1/onboarding/applications");
        assertThat(draftModel.hasLink("get-merchant-application")).isFalse();

        GetBusinessMerchantApplicationResponse pendingReview = new GetBusinessMerchantApplicationResponse(
                "mer-1", "user-1", "THIRD_PARTY", "PENDING_REVIEW", "SG",
                "Urban Wear Pte Ltd", "Urban Wear", "owner@urban.test", "+6591234567",
                "SG", "UEN-123", null,
                true, true, true
        );

        EntityModel<GetBusinessMerchantApplicationResponse> pendingModel = assembler.toModel(pendingReview);
        assertThat(pendingModel.hasLink("self")).isTrue();
        assertThat(pendingModel.hasLink("update-merchant")).isFalse();
        assertThat(pendingModel.hasLink("submit-application")).isFalse();
        assertThat(pendingModel.hasLink("create-b2c-application")).isFalse();
    }

    @Test
    void toModel_emitsCreateB2CApplicationOnlyForRejectedAndClosedStatuses() {
        GetBusinessMerchantApplicationResponse rejected = new GetBusinessMerchantApplicationResponse(
                "mer-1", "user-1", "THIRD_PARTY", "REJECTED", "SG",
                "Urban Wear Pte Ltd", "Urban Wear", "owner@urban.test", "+6591234567",
                "SG", "UEN-123", "Incomplete documents",
                true, true, true
        );
        EntityModel<GetBusinessMerchantApplicationResponse> rejectedModel = assembler.toModel(rejected);
        assertThat(rejectedModel.hasLink("create-b2c-application")).isTrue();
        assertThat(rejectedModel.getRequiredLink("create-b2c-application").getHref())
                .endsWith("/api/v1/onboarding/applications/b2c");
        assertThat(rejectedModel.hasLink("update-merchant")).isFalse();
        assertThat(rejectedModel.hasLink("submit-application")).isFalse();

        GetBusinessMerchantApplicationResponse closed = new GetBusinessMerchantApplicationResponse(
                "mer-2", "user-1", "THIRD_PARTY", "CLOSED", "SG",
                "Urban Wear Pte Ltd", "Urban Wear", "owner@urban.test", "+6591234567",
                "SG", "UEN-123", "Closed by owner",
                true, true, true
        );
        EntityModel<GetBusinessMerchantApplicationResponse> closedModel = assembler.toModel(closed);
        assertThat(closedModel.hasLink("create-b2c-application")).isTrue();

        GetBusinessMerchantApplicationResponse active = new GetBusinessMerchantApplicationResponse(
                "mer-3", "user-1", "THIRD_PARTY", "ACTIVE", "SG",
                "Urban Wear Pte Ltd", "Urban Wear", "owner@urban.test", "+6591234567",
                "SG", "UEN-123", null,
                true, true, true
        );
        EntityModel<GetBusinessMerchantApplicationResponse> activeModel = assembler.toModel(active);
        assertThat(activeModel.hasLink("create-b2c-application")).isFalse();

        GetBusinessMerchantApplicationResponse suspended = new GetBusinessMerchantApplicationResponse(
                "mer-4", "user-1", "THIRD_PARTY", "SUSPENDED", "SG",
                "Urban Wear Pte Ltd", "Urban Wear", "owner@urban.test", "+6591234567",
                "SG", "UEN-123", "Review",
                true, true, true
        );
        EntityModel<GetBusinessMerchantApplicationResponse> suspendedModel = assembler.toModel(suspended);
        assertThat(suspendedModel.hasLink("create-b2c-application")).isFalse();
    }
}
