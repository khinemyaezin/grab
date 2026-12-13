package com.grab.security.adapter.aop;

import com.grab.security.core.scope.*;

import com.grab.security.adapter.security.ActorAuthenticationToken;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.ScopeDeclaration;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScopeValidationAspectTest {

    private final AtomicInteger targetInvocations = new AtomicInteger();

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
        targetInvocations.set(0);
    }

    @Test
    void extractsRecordNestedFieldAndDirectParameterAndBlocksMethodOnDenial() {
        ProtectedTarget proxy = createProxy(targetInvocations);

        setActor("merchant.account", "mer-9");
        String created = proxy.createLocation(new CreateLocationRequest("mer-9", "Warehouse A"));
        assertThat(created).isEqualTo("created:mer-9");
        assertThat(targetInvocations.get()).isEqualTo(1);

        assertThatThrownBy(() -> proxy.createLocation(new CreateLocationRequest("mer-OTHER", "Warehouse B")))
                .isInstanceOf(ScopeAuthorizationException.class);
        assertThat(targetInvocations.get()).isEqualTo(1);

        setActor("inventory.fulfillment-location", "loc-1");
        String zoneResult = proxy.updateZone("zone-1");
        assertThat(zoneResult).isEqualTo("updated:zone-1");
        assertThat(targetInvocations.get()).isEqualTo(2);

        assertThatThrownBy(() -> proxy.updateZone("zone-other"))
                .isInstanceOf(ScopeAuthorizationException.class);
        assertThat(targetInvocations.get()).isEqualTo(2);
    }

    @Test
    void extractsEventRecordFieldOnListenerMethodsAndFailsClosedOnMethodCallExpressions() {
        ProtectedTarget proxy = createProxy(targetInvocations);

        setActor("merchant.account", "mer-9");
        proxy.onInventoryEvent(new InventoryAdjustedEvent("mer-9"));
        assertThat(targetInvocations.get()).isEqualTo(1);

        assertThatThrownBy(() -> proxy.dangerousExpression("mer-9"))
                .isInstanceOf(ScopeAuthorizationException.class);
        assertThat(targetInvocations.get()).isEqualTo(1);
    }

    private static ProtectedTarget createProxy(AtomicInteger counter) {
        ScopeHierarchyGraph graph = ScopeHierarchyGraph.fromDeclarations(List.of(
                new ScopeDeclaration("merchant.account", null),
                new ScopeDeclaration("inventory.fulfillment-location", "merchant.account")
        ));
        ScopeTargetResolver zoneResolver = new ScopeTargetResolver() {
            @Override
            public String resourceType() {
                return "inventory.zone";
            }

            @Override
            public ScopeTargetResolution resolve(String resourceId) {
                if ("zone-1".equals(resourceId)) {
                    return ScopeTargetResolution.Owned.of(
                            new ScopeBinding("inventory.fulfillment-location", "loc-1"),
                            new ScopeBinding("merchant.account", "mer-9")
                    );
                }
                return ScopeTargetResolution.Owned.of(
                        new ScopeBinding("inventory.fulfillment-location", "loc-99"),
                        new ScopeBinding("merchant.account", "mer-99")
                );
            }
        };
        ScopeAuthorizationEngine engine = new ScopeAuthorizationEngine(graph, List.of(zoneResolver));
        ScopeValidationAspect aspect = new ScopeValidationAspect(engine);
        AspectJProxyFactory factory = new AspectJProxyFactory(new ProtectedTarget(counter));
        factory.setProxyTargetClass(true);
        factory.addAspect(aspect);
        return factory.getProxy();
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

    record CreateLocationRequest(String merchantId, String name) {
    }

    record InventoryAdjustedEvent(String merchantId) {
    }

    static class ProtectedTarget {

        private final AtomicInteger counter;

        ProtectedTarget(AtomicInteger counter) {
            this.counter = counter;
        }

        @RequireScope(allowedScopes = "merchant.account", scopeId = "request.merchantId")
        String createLocation(CreateLocationRequest request) {
            counter.incrementAndGet();
            return "created:" + request.merchantId();
        }

        @RequireScope(
                allowedScopes = "inventory.fulfillment-location",
                resourceType = "inventory.zone",
                resourceId = "zoneId"
        )
        String updateZone(String zoneId) {
            counter.incrementAndGet();
            return "updated:" + zoneId;
        }

        @RequireScope(allowedScopes = "merchant.account", scopeId = "event.merchantId")
        void onInventoryEvent(InventoryAdjustedEvent event) {
            counter.incrementAndGet();
        }

        @RequireScope(allowedScopes = "merchant.account", scopeId = "T(java.lang.System).getProperty('user.name')")
        void dangerousExpression(String fallback) {
            counter.incrementAndGet();
        }
    }
}
