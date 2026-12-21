package com.grab.service.sellerbff.internal.adapter.inbound.rest.controller;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.AccessContextModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.assembler.CurrentUserProfileModelAssembler;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc.SellerOidcRoutes;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.service.SellerAccessContextCommandService;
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

    private SellerAccessContextCommandService accessContextCommandService;
    private SellerSessionController controller;

    @BeforeEach
    void setUp() {
        SellerProfileQueryService profileQueryService = mock(SellerProfileQueryService.class);
        SellerAccessContextQueryService accessContextQueryService = mock(SellerAccessContextQueryService.class);
        accessContextCommandService = mock(SellerAccessContextCommandService.class);
        CurrentUserProfileModelAssembler profileModelAssembler = mock(CurrentUserProfileModelAssembler.class);
        AccessContextModelAssembler contextModelAssembler = mock(AccessContextModelAssembler.class);
        controller = new SellerSessionController(
                profileQueryService,
                accessContextQueryService,
                accessContextCommandService,
                profileModelAssembler,
                contextModelAssembler
        );
    }

    @Test
    void selectContextStoresPendingAssignmentThroughCommandServiceAndRedirects() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/identity/session/access-assignments/assign-42/selection");

        ResponseEntity<Void> response = controller.selectContext("assign-42", request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SEE_OTHER);
        HttpHeaders headers = response.getHeaders();
        URI location = headers.getLocation();
        assertThat(location).isEqualTo(SellerOidcRoutes.SELECT_CONTEXT_URI);
        verify(accessContextCommandService).storePendingContextSelection(request, "assign-42");
    }

    @Test
    void switchContextPostClearsPendingAssignmentThroughCommandServiceAndRedirects() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/identity/session/access-assignments/selection");

        ResponseEntity<Void> response = controller.switchContext(request);

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.SEE_OTHER);
        HttpHeaders headers = response.getHeaders();
        URI location = headers.getLocation();
        assertThat(location).isEqualTo(SellerOidcRoutes.SELECT_CONTEXT_URI);
        verify(accessContextCommandService).clearPendingContextSelection(request);
    }
}
