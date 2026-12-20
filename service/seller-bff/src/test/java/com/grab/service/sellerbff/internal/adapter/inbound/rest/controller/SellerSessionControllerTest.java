package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessContextModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.CurrentUserProfileModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.PendingContextSwitchStore;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerAccessContextQueryService;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerProfileQueryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import java.net.URI;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class SellerSessionControllerTest {

    private PendingContextSwitchStore pendingContextSwitchStore;
    private SellerSessionController controller;

    @BeforeEach
    void setUp() {
        SellerProfileQueryService profileQueryService = mock(SellerProfileQueryService.class);
        SellerAccessContextQueryService accessContextQueryService = mock(SellerAccessContextQueryService.class);
        CurrentUserProfileModelAssembler profileModelAssembler = mock(CurrentUserProfileModelAssembler.class);
        AccessContextModelAssembler contextModelAssembler = mock(AccessContextModelAssembler.class);
        pendingContextSwitchStore = mock(PendingContextSwitchStore.class);
        controller = new SellerSessionController(
                profileQueryService,
                accessContextQueryService,
                profileModelAssembler,
                contextModelAssembler,
                pendingContextSwitchStore
        );
    }

    @Test
    void selectContextStoresPendingAssignmentAndRedirects() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/identity/session/access-assignments/assign-42/selection");

        ResponseEntity<Void> response = controller.selectContext("assign-42", request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SEE_OTHER);
        HttpHeaders headers = response.getHeaders();
        URI location = headers.getLocation();
        assertThat(location).isEqualTo(SellerOidcRoutes.SELECT_CONTEXT_URI);
        verify(pendingContextSwitchStore).store(request, "assign-42");
    }

    @Test
    void switchContextPostClearsPendingAssignmentAndRedirects() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/identity/session/access-assignments/selection");

        ResponseEntity<Void> response = controller.switchContext(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SEE_OTHER);
        HttpHeaders headers = response.getHeaders();
        URI location = headers.getLocation();
        assertThat(location).isEqualTo(SellerOidcRoutes.SELECT_CONTEXT_URI);
        verify(pendingContextSwitchStore).clear(request);
    }

    @Test
    void switchContextGetClearsPendingAssignmentAndRedirects() {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/identity/session/access-assignments/selection");

        ResponseEntity<Void> response = controller.switchContextGet(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SEE_OTHER);
        HttpHeaders headers = response.getHeaders();
        URI location = headers.getLocation();
        assertThat(location).isEqualTo(SellerOidcRoutes.SELECT_CONTEXT_URI);
        verify(pendingContextSwitchStore).clear(request);
    }
}
