package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessInvitationModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.AcceptMerchantInvitationRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantInvitationResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/identity/session/access-invitations")
@RequiredArgsConstructor
public class SellerSessionAccessInvitationController {

    private final SellerMerchantCommandService commandService;
    private final SellerMerchantQueryService queryService;
    private final AccessInvitationModelAssembler invitationModelAssembler;
    private final MerchantMemberModelAssembler memberModelAssembler;

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<MerchantInvitationResponse>>> listAccessInvitations() {
        List<MerchantInvitationResponse> invitations = queryService.listMyPendingInvitations();
        CollectionModel<EntityModel<MerchantInvitationResponse>> collection =
                invitationModelAssembler.listAccessInvitationsModel(invitations);
        return ResponseEntity.ok(collection);
    }

    @PostMapping("/acceptance")
    public ResponseEntity<EntityModel<MerchantMemberResponse>> acceptAccessInvitationByToken(
            @Valid @RequestBody AcceptMerchantInvitationRequest request
    ) {
        MerchantMemberResponse response = commandService.acceptInvitationByToken(request);
        EntityModel<MerchantMemberResponse> model = memberModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }

    @PostMapping("/{invitationId}/acceptance")
    public ResponseEntity<EntityModel<MerchantMemberResponse>> acceptAccessInvitation(
            @PathVariable String invitationId
    ) {
        AcceptMerchantInvitationRequest request = new AcceptMerchantInvitationRequest(invitationId, null);
        MerchantMemberResponse response = commandService.acceptInvitationByToken(request);
        EntityModel<MerchantMemberResponse> model = memberModelAssembler.toModel(response);
        return ResponseEntity.ok(model);
    }
}
