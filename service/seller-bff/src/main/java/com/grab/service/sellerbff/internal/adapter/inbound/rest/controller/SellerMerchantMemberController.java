package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.MerchantMemberModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateMemberRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.MerchantMemberResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerMerchantQueryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/merchants/{merchantId}/members")
@RequiredArgsConstructor
public class SellerMerchantMemberController {

    private final SellerMerchantCommandService commandService;
    private final SellerMerchantQueryService queryService;
    private final MerchantMemberModelAssembler modelAssembler;

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<MerchantMemberResponse>>> listMembers(
            @PathVariable String merchantId) {
        List<MerchantMemberResponse> results = queryService.listMembers(merchantId);
        return ResponseEntity.ok(modelAssembler.listMembersModel(results, merchantId));
    }

    @GetMapping("/{memberId}")
    public ResponseEntity<EntityModel<MerchantMemberResponse>> getMember(
            @PathVariable String merchantId,
            @PathVariable String memberId) {
        return queryService.getMember(merchantId, memberId)
                .map(modelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @PatchMapping("/{memberId}/role")
    public ResponseEntity<EntityModel<MerchantMemberResponse>> updateRole(
            @PathVariable String merchantId,
            @PathVariable String memberId,
            @Valid @RequestBody UpdateMemberRoleRequest request,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        MerchantMemberResponse response = commandService.updateMemberRole(
                merchantId, memberId, principal.getPlatformUserId(), request);
        return ResponseEntity.ok(modelAssembler.toModel(response));
    }

    @DeleteMapping("/{memberId}")
    public ResponseEntity<Void> removeMember(
            @PathVariable String merchantId,
            @PathVariable String memberId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        commandService.removeMember(merchantId, memberId, principal.getPlatformUserId());
        return ResponseEntity.noContent().build();
    }
}
