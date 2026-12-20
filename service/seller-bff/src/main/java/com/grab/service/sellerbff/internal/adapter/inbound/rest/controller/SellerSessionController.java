package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessContextModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.CurrentUserProfileModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.AccessContextResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.CurrentUserProfileResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerAccessContextCommandService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerAccessContextQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProfileQueryService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/identity/session")
@RequiredArgsConstructor
public class SellerSessionController {

    private final SellerProfileQueryService profileQueryService;
    private final SellerAccessContextQueryService accessContextQueryService;
    private final SellerAccessContextCommandService accessContextCommandService;
    private final CurrentUserProfileModelAssembler profileModelAssembler;
    private final AccessContextModelAssembler contextModelAssembler;

    @GetMapping
    public ResponseEntity<EntityModel<CurrentUserProfileResponse>> getSession(
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        return profileQueryService.getProfile(principal)
                .map(profileModelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/access-assignments")
    public ResponseEntity<CollectionModel<EntityModel<AccessContextResponse>>> listAccessAssignments(
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        List<AccessContextResponse> responses = accessContextQueryService.listContexts(principal);
        CollectionModel<EntityModel<AccessContextResponse>> collection = contextModelAssembler.toCollectionModel(responses);
        return ResponseEntity.ok(collection);
    }

    @PostMapping("/access-assignments/selection")
    public ResponseEntity<Void> switchContext(HttpServletRequest request) {
        accessContextCommandService.clearPendingContextSelection(request);
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(SellerOidcRoutes.SELECT_CONTEXT_URI).build();
    }

    @PostMapping("/access-assignments/{assignmentId}/selection")
    public ResponseEntity<Void> selectContext(@PathVariable String assignmentId, HttpServletRequest request) {
        accessContextCommandService.storePendingContextSelection(request, assignmentId);
        return ResponseEntity.status(HttpStatus.SEE_OTHER).location(SellerOidcRoutes.SELECT_CONTEXT_URI).build();
    }
}
