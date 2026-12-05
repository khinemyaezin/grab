package com.grab.service.authorizationserver.adapter.inbound.web;

import com.grab.service.authorizationserver.core.user.SelectedContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class HttpSessionSelectedContextStoreTest {
    private HttpSessionSelectedContextStore store;

    @BeforeEach
    void setUp() {
        store = new HttpSessionSelectedContextStore();
    }

    @AfterEach
    void tearDown() {
        RequestContextHolder.resetRequestAttributes();
    }

    @Test
    void savesFindsAndClearsSelectedContext() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        SelectedContext context = new SelectedContext("assign-1", "platform-1", "merchant.account",
                "m-1", "MERCHANT_OWNER", "Acme", Set.of("orders:read"), false);

        assertThat(store.find(request)).isEmpty();

        store.save(request, context);
        assertThat(store.find(request)).contains(context);

        RequestContextHolder.setRequestAttributes(new ServletRequestAttributes(request));
        assertThat(store.current()).contains(context);

        store.clear(request);
        assertThat(store.find(request)).isEmpty();
    }

    @Test
    void marksAndConsumesJustSelectedFlagOnce() {
        MockHttpServletRequest request = new MockHttpServletRequest();
        SelectedContext context = SelectedContext.onboarding("platform-2");

        store.saveAndMarkJustSelected(request, context);

        assertThat(store.find(request)).contains(context);
        assertThat(store.consumeJustSelected(request)).isTrue();
        assertThat(store.consumeJustSelected(request)).isFalse();
    }
}
