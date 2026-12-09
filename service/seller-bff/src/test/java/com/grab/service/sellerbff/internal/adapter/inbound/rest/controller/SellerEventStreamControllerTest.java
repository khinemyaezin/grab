package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.framework.security.AccessContext;
import com.grab.framework.security.AuthenticatedActor;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.principal.SellerSecurityPrincipal;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.sse.SseHub;
import org.junit.jupiter.api.Test;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SellerEventStreamControllerTest {

    @Test
    void opensAuthenticatedSseStreamForPrincipalUserAndScope() {
        SseHub sseHub = mock(SseHub.class);
        SseEmitter expectedEmitter = new SseEmitter(60_000L);
        when(sseHub.open("user-7", "merchant-3", "evt-10")).thenReturn(expectedEmitter);

        SellerEventStreamController controller = new SellerEventStreamController(sseHub);
        AccessContext accessContext = new AccessContext("assign-1", "merchant.account", "merchant-3");
        AuthenticatedActor actor = new AuthenticatedActor(
                "user-7",
                "grab-iam",
                "sub-7",
                "seller@example.com",
                Set.of("MERCHANT_OWNER"),
                Set.of("CATALOG_READ"),
                accessContext,
                0L
        );
        SellerSecurityPrincipal principal = new SellerSecurityPrincipal(actor);

        SseEmitter emitter = controller.stream(principal, "evt-10");

        assertThat(emitter).isSameAs(expectedEmitter);
        verify(sseHub).open("user-7", "merchant-3", "evt-10");
    }
}
