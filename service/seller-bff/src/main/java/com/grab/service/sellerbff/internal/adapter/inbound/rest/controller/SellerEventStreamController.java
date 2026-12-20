package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.sse.SseHub;
import io.swagger.v3.oas.annotations.Operation;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Objects;

@RestController
@RequestMapping("/api/v1/events")
public class SellerEventStreamController {

    private final SseHub sseHub;

    public SellerEventStreamController(SseHub sseHub) {
        this.sseHub = Objects.requireNonNull(sseHub, "sseHub is required");
    }

    @GetMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(description = "Opens an authenticated Server-Sent Events stream for real-time seller notifications.")
    public SseEmitter stream(
            @AuthenticationPrincipal SellerSecurityPrincipal principal,
            @RequestHeader(value = "Last-Event-ID", required = false) String lastEventId
    ) {
        String platformUserId = principal.requiredPlatformUserId();
        String scopeId = principal.requiredScopeId();
        return sseHub.open(platformUserId, scopeId, lastEventId);
    }
}
