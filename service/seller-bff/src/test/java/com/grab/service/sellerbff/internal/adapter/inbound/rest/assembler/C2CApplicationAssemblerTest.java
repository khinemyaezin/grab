package com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetC2CApplicationResponse;
import org.junit.jupiter.api.Test;
import org.springframework.hateoas.EntityModel;

import static org.assertj.core.api.Assertions.assertThat;

class C2CApplicationAssemblerTest {

    private final C2CApplicationAssembler assembler = new C2CApplicationAssembler();

    @Test
    void toModel_requiresAddressInfoBeforeEmittingSubmitLink() {
        GetC2CApplicationResponse missingAddress = new GetC2CApplicationResponse(
                "mer-c2c", "user-1", "C2C_SELLER", "DRAFT", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                null, null, null, null, null, null, null,
                true, true, false
        );

        EntityModel<GetC2CApplicationResponse> missingModel = assembler.toModel(missingAddress);
        assertThat(missingModel.getRequiredLink("self").getHref()).endsWith("/api/v1/onboarding/applications/c2c");
        assertThat(missingModel.hasLink("update-merchant")).isTrue();
        assertThat(missingModel.hasLink("submit-application")).isFalse();

        GetC2CApplicationResponse complete = new GetC2CApplicationResponse(
                "mer-c2c", "user-1", "C2C_SELLER", "DRAFT", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG", null,
                true, true, true
        );

        EntityModel<GetC2CApplicationResponse> completeModel = assembler.toModel(complete);
        assertThat(completeModel.hasLink("update-merchant")).isTrue();
        assertThat(completeModel.getRequiredLink("update-merchant").getHref()).endsWith("/api/v1/merchants/mer-c2c");
        assertThat(completeModel.hasLink("submit-application")).isTrue();
        assertThat(completeModel.getRequiredLink("submit-application").getHref()).endsWith("/api/v1/onboarding/applications");

        GetC2CApplicationResponse active = new GetC2CApplicationResponse(
                "mer-c2c", "user-1", "C2C_SELLER", "ACTIVE", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG", null,
                true, true, true
        );

        EntityModel<GetC2CApplicationResponse> activeModel = assembler.toModel(active);
        assertThat(activeModel.hasLink("update-merchant")).isFalse();
        assertThat(activeModel.hasLink("submit-application")).isFalse();
        assertThat(activeModel.hasLink("create-c2c-application")).isFalse();
    }

    @Test
    void toModel_emitsCreateC2CApplicationOnlyForRejectedAndClosedStatuses() {
        GetC2CApplicationResponse rejected = new GetC2CApplicationResponse(
                "mer-c2c-1", "user-1", "C2C_SELLER", "REJECTED", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG", "Invalid address",
                true, true, true
        );
        EntityModel<GetC2CApplicationResponse> rejectedModel = assembler.toModel(rejected);
        assertThat(rejectedModel.hasLink("create-c2c-application")).isTrue();
        assertThat(rejectedModel.getRequiredLink("create-c2c-application").getHref())
                .endsWith("/api/v1/onboarding/applications/c2c");
        assertThat(rejectedModel.hasLink("update-merchant")).isFalse();
        assertThat(rejectedModel.hasLink("submit-application")).isFalse();

        GetC2CApplicationResponse closed = new GetC2CApplicationResponse(
                "mer-c2c-2", "user-1", "C2C_SELLER", "CLOSED", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG", "Closed",
                true, true, true
        );
        EntityModel<GetC2CApplicationResponse> closedModel = assembler.toModel(closed);
        assertThat(closedModel.hasLink("create-c2c-application")).isTrue();

        GetC2CApplicationResponse suspended = new GetC2CApplicationResponse(
                "mer-c2c-3", "user-1", "C2C_SELLER", "SUSPENDED", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG", "Review",
                true, true, true
        );
        EntityModel<GetC2CApplicationResponse> suspendedModel = assembler.toModel(suspended);
        assertThat(suspendedModel.hasLink("create-c2c-application")).isFalse();
    }
}
