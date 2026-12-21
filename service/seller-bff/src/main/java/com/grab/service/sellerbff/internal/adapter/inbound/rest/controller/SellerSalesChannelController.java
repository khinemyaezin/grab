package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.SalesChannelModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SalesChannelResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerSalesChannelQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.hateoas.CollectionModel;
import org.springframework.hateoas.EntityModel;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/sales-channels")
@RequiredArgsConstructor
public class SellerSalesChannelController {

    private final SellerSalesChannelQueryService queryService;
    private final SalesChannelModelAssembler modelAssembler;

    @GetMapping("/{salesChannelId}")
    public ResponseEntity<EntityModel<SalesChannelResponse>> getChannel(
            @PathVariable String salesChannelId,
            @AuthenticationPrincipal SellerSecurityPrincipal principal) {
        String merchantId = principal.requiredScopeId();
        Optional<SalesChannelResponse> channelOpt = queryService.getChannelById(salesChannelId, merchantId);
        return channelOpt
                .map(modelAssembler::toModel)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping
    public ResponseEntity<CollectionModel<EntityModel<SalesChannelResponse>>> listChannels(
            @AuthenticationPrincipal SellerSecurityPrincipal principal,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        String merchantId = principal.requiredScopeId();
        List<SalesChannelResponse> channels = queryService.listChannels(merchantId, page, size);
        CollectionModel<EntityModel<SalesChannelResponse>> model = modelAssembler.listChannelsModel(channels, page, size);
        return ResponseEntity.ok(model);
    }
}
