package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.BusinessMerchantApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.C2CApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.StartMerchantApplicationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.SubmitMerchantApplicationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetBusinessMerchantApplicationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetC2CApplicationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantApplicationApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.hateoas.MediaTypes;
import org.springframework.hateoas.RepresentationModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/onboarding/applications")
@RequiredArgsConstructor
public class SellerMerchantApplicationController {

    private final SellerMerchantCommandService merchantCommandService;
    private final SellerC2CApplicationCommandService c2CApplicationCommandService;
    private final SellerC2CApplicationQueryService c2CApplicationQueryService;
    private final SellerBusinessMerchantApplicationCommandService businessCommandService;
    private final SellerBusinessMerchantApplicationQueryService businessQueryService;
    private final MerchantModelAssembler merchantModelAssembler;
    private final C2CApplicationAssembler c2CApplicationAssembler;
    private final BusinessMerchantApplicationAssembler businessMerchantApplicationAssembler;

    @GetMapping(produces = MediaTypes.HAL_JSON_VALUE)
    public ResponseEntity<RepresentationModel<?>> getApplication() {
        RepresentationModel<?> model = new RepresentationModel<>();
        model.add(SellerMerchantApplicationApiLinks.getApplication().withSelfRel());
        model.add(SellerMerchantApplicationApiLinks.getB2CApplication());
        model.add(SellerMerchantApplicationApiLinks.getC2CApplication());
        model.add(SellerMerchantApplicationApiLinks.createB2CApplication());
        model.add(SellerMerchantApplicationApiLinks.createC2CApplication());
        return ResponseEntity.ok(model);
    }

    @PostMapping
    public ResponseEntity<EntityModel<MerchantResponse>> submitApplication(
            @Valid @RequestBody SubmitMerchantApplicationRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantResponse response = merchantCommandService.submitApplication(
                request.applicationId(), principal.getPlatformUserId());
        return ResponseEntity.ok(merchantModelAssembler.toCommandModel(response));
    }

    @GetMapping("/b2c")
    public ResponseEntity<EntityModel<GetBusinessMerchantApplicationResponse>> getB2CApplication(
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        GetBusinessMerchantApplicationResponse response = businessQueryService
                .getBusinessApplication(principal.getPlatformUserId());
        if (response == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(businessMerchantApplicationAssembler.toModel(response));
    }

    @PostMapping("/b2c")
    public ResponseEntity<EntityModel<MerchantResponse>> createB2CApplication(
            @Valid @RequestBody StartMerchantApplicationRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantResponse response = businessCommandService.startBusinessApplication(
                principal.getPlatformUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(merchantModelAssembler.toOnboardingCommandModel(response));
    }

    @GetMapping("/c2c")
    public ResponseEntity<EntityModel<GetC2CApplicationResponse>> getC2CApplication(
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        GetC2CApplicationResponse response = c2CApplicationQueryService
                .getC2CApplication(principal.getPlatformUserId());
        if (response == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(c2CApplicationAssembler.toModel(response));
    }

    @PostMapping("/c2c")
    public ResponseEntity<EntityModel<MerchantResponse>> createC2CApplication(
            @Valid @RequestBody StartMerchantApplicationRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantResponse response = c2CApplicationCommandService.startC2CApplication(
                principal.getPlatformUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(merchantModelAssembler.toOnboardingCommandModel(response));
    }
}
