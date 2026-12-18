package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.InviteMemberRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.hateoas.SellerMerchantMemberApiLinks;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;

@RestController
@RequestMapping("/api/v1/merchants/{merchantId}/access-invitations")
@RequiredArgsConstructor
public class SellerMerchantAccessInvitationController {

    private final SellerMerchantCommandService commandService;
    private final MerchantMemberModelAssembler modelAssembler;

    @PostMapping
    public ResponseEntity<EntityModel<MerchantMemberResponse>> createMerchantAccessInvitation(
            @PathVariable String merchantId,
            @Valid @RequestBody InviteMemberRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        String scopeKey = principal.getScopeKey().orElse(null);
        String scopeId = principal.getScopeId().orElse(null);
        MerchantMemberResponse response = commandService.inviteMember(
                merchantId, principal.getPlatformUserId(), scopeKey, scopeId, request);
        URI location = SellerMerchantMemberApiLinks.getMember(merchantId, response.memberId()).toUri();
        return ResponseEntity.created(location).body(modelAssembler.toModel(response));
    }
}
