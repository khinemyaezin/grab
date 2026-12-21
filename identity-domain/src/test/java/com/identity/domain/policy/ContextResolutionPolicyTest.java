package com.identity.domain.policy;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ContextResolutionPolicyTest {

    @Test
    void resolveSingleReturnsElementOnlyWhenExactlyOneExists() {
        assertThat(ContextResolutionPolicy.resolveSingle(List.of())).isEmpty();
        assertThat(ContextResolutionPolicy.resolveSingle(List.of("store-1"))).contains("store-1");
        assertThat(ContextResolutionPolicy.resolveSingle(List.of("store-1", "store-2"))).isEmpty();
    }

    @Test
    void requiresSelectionOnlyWhenMultipleContextsExist() {
        assertThat(ContextResolutionPolicy.requiresSelection(0)).isFalse();
        assertThat(ContextResolutionPolicy.requiresSelection(1)).isFalse();
        assertThat(ContextResolutionPolicy.requiresSelection(2)).isTrue();
    }
}
