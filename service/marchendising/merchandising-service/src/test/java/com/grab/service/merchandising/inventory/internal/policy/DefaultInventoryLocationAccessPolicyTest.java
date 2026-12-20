package com.grab.service.merchandising.inventory.internal.policy;

import com.grab.security.adapter.security.ActorAuthenticationToken;
import com.grab.framework.id.Id;
import com.grab.framework.id.impl.CommonId;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.ScopeDeclaration;
import com.grab.security.core.scope.ScopeHierarchyGraph;
import com.inventory.application.exception.InventoryServiceException;
import com.inventory.domain.aggregate.Location;
import com.inventory.domain.enums.LocationType;
import com.inventory.domain.valueobject.Address;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DefaultInventoryLocationAccessPolicyTest {

    private final ScopeHierarchyGraph hierarchyGraph = ScopeHierarchyGraph.fromDeclarations(List.of(
            new ScopeDeclaration("merchant.account", null),
            new ScopeDeclaration("merchant.storefront", "merchant.account"),
            new ScopeDeclaration("inventory.fulfillment-location", "merchant.account")
    ));

    private final DefaultInventoryLocationAccessPolicy policy =
            new DefaultInventoryLocationAccessPolicy(hierarchyGraph);

    private final Location location = Location.create(
            new CommonId("loc-1"),
            new CommonId("mer-9"),
            "WH-1",
            "Main Warehouse",
            LocationType.WAREHOUSE,
            new Address("1 Main St", null, "Singapore", "SG", "018989", "SG")
    );

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void enforcesOwnershipFromExplicitScopeOrSecurityContextFallback() {
        assertThatCode(() -> policy.requireAccess("merchant.account", "mer-9", location))
                .doesNotThrowAnyException();
        assertThatCode(() -> policy.requireAccess("inventory.fulfillment-location", "loc-1", location))
                .doesNotThrowAnyException();
        assertThatCode(() -> policy.requireAccess("global", "*", location))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> policy.requireAccess("merchant.account", "mer-other", location))
                .isInstanceOf(InventoryServiceException.class);
        assertThatThrownBy(() -> policy.requireAccess("merchant.storefront", "store-1", location))
                .isInstanceOf(InventoryServiceException.class);

        setActor("merchant.account", "mer-9");
        assertThatCode(() -> policy.requireAccess(null, null, location))
                .doesNotThrowAnyException();

        setActor("merchant.account", "mer-other");
        assertThatThrownBy(() -> policy.requireAccess(null, null, location))
                .isInstanceOf(InventoryServiceException.class);
    }

    @Test
    void failsClosedWhenNoExplicitScopeAndNoAuthenticatedActor() {
        assertThatThrownBy(() -> policy.requireAccess(null, null, location))
                .isInstanceOf(InventoryServiceException.class);
    }

    private static void setActor(String scopeKey, String scopeId) {
        AuthenticatedActor actor = new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of("MERCHANT_OWNER"),
                Set.of("INVENTORY_WRITE"),
                new AccessContext("assign-1", scopeKey, scopeId),
                1L
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new ActorAuthenticationToken(actor, "jwt"));
        SecurityContextHolder.setContext(context);
    }
}
