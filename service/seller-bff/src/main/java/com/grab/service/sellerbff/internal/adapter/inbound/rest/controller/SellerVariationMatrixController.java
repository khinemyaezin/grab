package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.VariationMatrixModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.VariationMatrixRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.VariationMatrixResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProductQueryService;
import io.swagger.v3.oas.annotations.Operation;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/catalog/variation-matrix")
@RequiredArgsConstructor
public class SellerVariationMatrixController {

    private final SellerProductQueryService productQueryService;
    private final VariationMatrixModelAssembler variationMatrixModelAssembler;

    @PostMapping
    @Operation(description = "HAL relation generate-variation-matrix computes variant combinations from selected types and options.")
    public ResponseEntity<EntityModel<VariationMatrixResponse>> generateVariationMatrix(
            @Valid @RequestBody VariationMatrixRequest request
    ) {
        VariationMatrixResponse response = productQueryService.generateVariationMatrix(request);
        EntityModel<VariationMatrixResponse> model = variationMatrixModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }
}
