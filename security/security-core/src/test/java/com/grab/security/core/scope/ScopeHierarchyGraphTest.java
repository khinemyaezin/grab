package com.grab.security.core.scope;

import com.grab.security.core.ScopeDeclaration;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScopeHierarchyGraphTest {

    @Test
    void buildsManifestHierarchyAndPrecomputesImpliedScopes() {
        List<ScopeDeclaration> declarations = List.of(
                new ScopeDeclaration("Merchant.Account", null),
                new ScopeDeclaration("merchant.storefront", "merchant.account"),
                new ScopeDeclaration("inventory.fulfillment-location", "merchant.account"),
                new ScopeDeclaration("legacy.retired", "merchant.account", ScopeDeclaration.Lifecycle.RETIRED),
                new ScopeDeclaration("orphan.child", "legacy.retired")
        );

        ScopeHierarchyGraph graph = ScopeHierarchyGraph.fromDeclarations(declarations);

        assertThat(graph.isRootScope("global")).isTrue();
        assertThat(graph.isRootScope(" GLOBAL ")).isTrue();
        assertThat(graph.isRootScope("merchant.account")).isFalse();

        assertThat(graph.isRegistered("merchant.account")).isTrue();
        assertThat(graph.isRegistered("legacy.retired")).isFalse();
        assertThat(graph.isEffective("merchant.account")).isTrue();
        assertThat(graph.isEffective("inventory.fulfillment-location")).isTrue();
        assertThat(graph.isEffective("orphan.child")).isFalse();
        assertThat(graph.isEffective("unknown.scope")).isFalse();

        Set<String> globalImplied = graph.impliedScopeKeys("global");
        assertThat(globalImplied).containsExactlyInAnyOrder(
                "global",
                "merchant.account",
                "merchant.storefront",
                "inventory.fulfillment-location"
        );

        Set<String> merchantImplied = graph.impliedScopeKeys("merchant.account");
        assertThat(merchantImplied).containsExactlyInAnyOrder(
                "merchant.account",
                "merchant.storefront",
                "inventory.fulfillment-location"
        );

        Set<String> locationImplied = graph.impliedScopeKeys("inventory.fulfillment-location");
        assertThat(locationImplied).containsExactly("inventory.fulfillment-location");

        assertThat(graph.implies("merchant.account", "inventory.fulfillment-location")).isTrue();
        assertThat(graph.implies("inventory.fulfillment-location", "merchant.account")).isFalse();
        assertThat(graph.implies("global", "unknown.scope")).isFalse();
        assertThat(graph.impliedScopeKeys("unknown.scope")).isEmpty();
        assertThat(graph.impliedScopeKeys("orphan.child")).isEmpty();
    }

    @Test
    void rejectsSelfParentConflictAndCycles() {
        List<ScopeDeclaration> selfParent = List.of(
                new ScopeDeclaration("test.self", "test.self")
        );
        assertThatThrownBy(() -> ScopeHierarchyGraph.fromDeclarations(selfParent))
                .isInstanceOf(IllegalArgumentException.class);

        List<ScopeDeclaration> conflict = List.of(
                new ScopeDeclaration("test.scope", "merchant.account"),
                new ScopeDeclaration("test.scope", "merchant.storefront")
        );
        assertThatThrownBy(() -> ScopeHierarchyGraph.fromDeclarations(conflict))
                .isInstanceOf(IllegalArgumentException.class);

        List<ScopeDeclaration> cycle = List.of(
                new ScopeDeclaration("cycle.a", "cycle.b"),
                new ScopeDeclaration("cycle.b", "cycle.a")
        );
        assertThatThrownBy(() -> ScopeHierarchyGraph.fromDeclarations(cycle))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
