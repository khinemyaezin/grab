package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.BusinessMerchantApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.C2CApplicationAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.StartMerchantApplicationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetBusinessMerchantApplicationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.GetC2CApplicationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerBusinessMerchantApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerC2CApplicationQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/merchants/applications")
@RequiredArgsConstructor
public class SellerMerchantApplicationController {

    private final SellerMerchantCommandService merchantCommandService;
    private final SellerMerchantQueryService merchantQueryService;
    private final SellerC2CApplicationCommandService c2CApplicationCommandService;
    private final SellerC2CApplicationQueryService c2CApplicationQueryService;
    private final SellerBusinessMerchantApplicationCommandService businessCommandService;
    private final SellerBusinessMerchantApplicationQueryService businessQueryService;
    private final MerchantModelAssembler merchantModelAssembler;
    private final C2CApplicationAssembler c2CApplicationAssembler;
    private final BusinessMerchantApplicationAssembler businessMerchantApplicationAssembler;

    @PostMapping
    public ResponseEntity<EntityModel<MerchantResponse>> startApplication(
            @Valid @RequestBody StartMerchantApplicationRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantResponse response = merchantCommandService.startApplication(
                principal.getPlatformUserId(), request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(response.merchantId())
                .toUri();
        return ResponseEntity.created(location).body(merchantModelAssembler.toCommandModel(response));
    }

    @GetMapping("/{applicationId}")
    public ResponseEntity<EntityModel<MerchantResponse>> getApplication(@PathVariable String applicationId) {
        return merchantQueryService.getMyApplication(applicationId)
                .map(merchantModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PostMapping("/{applicationId}/submit")
    public ResponseEntity<EntityModel<MerchantResponse>> submitApplication(
            @PathVariable String applicationId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantResponse response = merchantCommandService.submitApplication(
                applicationId, principal.getPlatformUserId());
        return ResponseEntity.ok(merchantModelAssembler.toCommandModel(response));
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
    public ResponseEntity<EntityModel<MerchantResponse>> startC2CApplication(
            @Valid @RequestBody StartMerchantApplicationRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantResponse response = c2CApplicationCommandService.startC2CApplication(
                principal.getPlatformUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(merchantModelAssembler.toCommandModel(response));
    }

    @GetMapping("/business")
    public ResponseEntity<EntityModel<GetBusinessMerchantApplicationResponse>> getBusinessApplication(
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        GetBusinessMerchantApplicationResponse response = businessQueryService
                .getBusinessApplication(principal.getPlatformUserId());
        if (response == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(businessMerchantApplicationAssembler.toModel(response));
    }

    @PostMapping("/business")
    public ResponseEntity<EntityModel<MerchantResponse>> startBusinessApplication(
            @Valid @RequestBody StartMerchantApplicationRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantResponse response = businessCommandService.startBusinessApplication(
                principal.getPlatformUserId(), request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(merchantModelAssembler.toCommandModel(response));
    }
}
