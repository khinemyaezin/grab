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
        assertThat(missingModel.hasLink("update-merchant-profile")).isTrue();
        assertThat(missingModel.hasLink("submit-merchant-application")).isFalse();

        GetC2CApplicationResponse complete = new GetC2CApplicationResponse(
                "mer-c2c", "user-1", "C2C_SELLER", "DRAFT", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG", null,
                true, true, true
        );

        EntityModel<GetC2CApplicationResponse> completeModel = assembler.toModel(complete);
        assertThat(completeModel.hasLink("update-merchant-profile")).isTrue();
        assertThat(completeModel.hasLink("submit-merchant-application")).isTrue();

        GetC2CApplicationResponse active = new GetC2CApplicationResponse(
                "mer-c2c", "user-1", "C2C_SELLER", "ACTIVE", "SG",
                "Alex Tan", "Alex Closet", "alex@test.com", "+6591112222",
                "12 Orchard Rd", null, "Singapore", null, "238858", "SG", null,
                true, true, true
        );

        EntityModel<GetC2CApplicationResponse> activeModel = assembler.toModel(active);
        assertThat(activeModel.hasLink("update-merchant-profile")).isFalse();
        assertThat(activeModel.hasLink("submit-merchant-application")).isFalse();
    }
}
