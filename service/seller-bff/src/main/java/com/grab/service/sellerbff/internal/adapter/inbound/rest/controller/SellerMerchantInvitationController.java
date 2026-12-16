package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.AcceptMerchantInvitationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import jakarta.validation.Valid;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/merchants/invitations")
public class SellerMerchantInvitationController {

    private final SellerMerchantCommandService commandService;
    private final SellerMerchantQueryService queryService;
    private final MerchantMemberModelAssembler modelAssembler;

    public SellerMerchantInvitationController(
            SellerMerchantCommandService commandService,
            SellerMerchantQueryService queryService,
            MerchantMemberModelAssembler modelAssembler
    ) {
        this.commandService = commandService;
        this.queryService = queryService;
        this.modelAssembler = modelAssembler;
    }

    @GetMapping("/me")
    public ResponseEntity<CollectionModel<EntityModel<MerchantInvitationResponse>>> listMyInvitations() {
        List<MerchantInvitationResponse> invitations = queryService.listMyPendingInvitations();
        CollectionModel<EntityModel<MerchantInvitationResponse>> collection = modelAssembler.listMyInvitationsModel(invitations);
        return ResponseEntity.ok(collection);
    }

    @PostMapping("/accept")
    public ResponseEntity<EntityModel<MerchantMemberResponse>> acceptInvitation(
            @Valid @RequestBody AcceptMerchantInvitationRequest request
    ) {
        MerchantMemberResponse response = commandService.acceptInvitationByToken(request);
        EntityModel<MerchantMemberResponse> model = modelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }
}
