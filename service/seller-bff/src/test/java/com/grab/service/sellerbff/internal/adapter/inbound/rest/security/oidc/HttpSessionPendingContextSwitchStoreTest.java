package com.grab.service.sellerbff.internal.adapter.inbound.rest.security.oidc;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.assertj.core.api.Assertions.assertThat;

class HttpSessionPendingContextSwitchStoreTest {

    private HttpSessionPendingContextSwitchStore store;

    @BeforeEach
    void setUp() {
        store = new HttpSessionPendingContextSwitchStore();
    }

    @Test
    void storesAndConsumesAssignmentIdOnce() {
        MockHttpServletRequest request = new MockHttpServletRequest();

        store.store(request, "assign-77");

        assertThat(store.consume(request)).contains("assign-77");
        assertThat(store.consume(request)).isEmpty();
    }

    @Test
    void clearsStoredAssignmentWhenBlankOrExplicitlyCleared() {
        MockHttpServletRequest request = new MockHttpServletRequest();

        store.store(request, "assign-77");
        store.store(request, "   ");
        assertThat(store.consume(request)).isEmpty();

        store.store(request, "assign-88");
        store.clear(request);
        assertThat(store.consume(request)).isEmpty();
    }
}
