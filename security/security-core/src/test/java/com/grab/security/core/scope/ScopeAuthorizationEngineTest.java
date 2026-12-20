package com.grab.security.core.scope;

import com.grab.framework.exception.ErrorCategory;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.ScopeDeclaration;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ScopeAuthorizationEngineTest {

    private final ScopeHierarchyGraph graph = ScopeHierarchyGraph.fromDeclarations(List.of(
            new ScopeDeclaration("merchant.account", null),
            new ScopeDeclaration("merchant.storefront", "merchant.account"),
            new ScopeDeclaration("inventory.fulfillment-location", "merchant.account")
    ));

    private final ScopeTargetResolver zoneResolver = new ScopeTargetResolver() {
        @Override
        public String resourceType() {
            return "inventory.zone";
        }

        @Override
        public ScopeTargetResolution resolve(String resourceId) {
            return switch (resourceId) {
                case "zone-1" -> ScopeTargetResolution.Owned.of(
                        new ScopeBinding("inventory.fulfillment-location", "loc-1"),
                        new ScopeBinding("merchant.account", "mer-9")
                );
                case "zone-missing" -> new ScopeTargetResolution.NotFound();
                case "zone-orphan" -> new ScopeTargetResolution.Unresolvable("Location missing");
                case "zone-null" -> null;
                case "zone-missing-ancestor" -> ScopeTargetResolution.Owned.of(
                        new ScopeBinding("inventory.fulfillment-location", "loc-1")
                );
                default -> new ScopeTargetResolution.NotFound();
            };
        }
    };

    private final ScopeAuthorizationEngine engine = new ScopeAuthorizationEngine(graph, List.of(zoneResolver));

    @Test
    void rejectsMissingActorAsUnauthorized() {
        ScopeRequirement requirement = ScopeRequirement.ofScopes(Set.of("merchant.account"));

        assertThatThrownBy(() -> engine.authorize(Optional.empty(), requirement))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ex -> {
                    ScopeAuthorizationException domainEx = (ScopeAuthorizationException) ex;
                    assertThat(domainEx.getMessageSource().kind()).isEqualTo(ErrorCategory.UNAUTHORIZED);
                    assertThat(domainEx.getMessageSource().code()).isEqualTo("sec.scope.actor_missing");
                });
    }

    @Test
    void rejectsMissingOrIncompleteAccessContextAsForbidden() {
        AuthenticatedActor noContextActor = actorWithContext(null);
        AuthenticatedActor blankScopeActor = actorWithContext(new AccessContext("a1", " ", "mer-9"));
        ScopeRequirement requirement = ScopeRequirement.ofScopes(Set.of("merchant.account"));

        assertThatThrownBy(() -> engine.authorize(Optional.of(noContextActor), requirement))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ex -> {
                    ScopeAuthorizationException domainEx = (ScopeAuthorizationException) ex;
                    assertThat(domainEx.getMessageSource().kind()).isEqualTo(ErrorCategory.FORBIDDEN);
                    assertThat(domainEx.getMessageSource().code()).isEqualTo("sec.scope.context_missing");
                });

        assertThatThrownBy(() -> engine.authorize(Optional.of(blankScopeActor), requirement))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ex -> {
                    ScopeAuthorizationException domainEx = (ScopeAuthorizationException) ex;
                    assertThat(domainEx.getMessageSource().code()).isEqualTo("sec.scope.context_missing");
                });
    }

    @Test
    void enforcesImpliedScopeHierarchyAndRejectsDisallowedOrUnregisteredScopes() {
        AuthenticatedActor storefrontActor = actorWithContext(new AccessContext("a1", "merchant.storefront", "store-1"));
        AuthenticatedActor unknownActor = actorWithContext(new AccessContext("a2", "unknown.scope", "u-1"));
        AuthenticatedActor merchantActor = actorWithContext(new AccessContext("a3", "merchant.account", "mer-9"));
        ScopeRequirement locationReq = ScopeRequirement.ofScopes(Set.of("inventory.fulfillment-location"));

        assertThatThrownBy(() -> engine.authorize(Optional.of(storefrontActor), locationReq))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);

        assertThatThrownBy(() -> engine.authorize(Optional.of(unknownActor), locationReq))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);

        assertThatCode(() -> engine.authorize(Optional.of(merchantActor), locationReq))
                .doesNotThrowAnyException();

        ScopeRequirement emptyReq = ScopeRequirement.ofScopes(Set.of());
        assertThatThrownBy(() -> engine.authorize(Optional.of(merchantActor), emptyReq))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);
    }

    @Test
    void checksExplicitScopeIdForNonRootAndBypassesForGlobalRoot() {
        AuthenticatedActor merchantActor = actorWithContext(new AccessContext("a1", "merchant.account", "mer-9"));
        AuthenticatedActor rootActor = actorWithContext(new AccessContext("a0", "global", "*"));

        ScopeRequirement matching = ScopeRequirement.withScopeId(Set.of("merchant.account"), Optional.of("mer-9"));
        ScopeRequirement mismatched = ScopeRequirement.withScopeId(Set.of("merchant.account"), Optional.of("mer-other"));
        ScopeRequirement missingResolved = ScopeRequirement.withScopeId(Set.of("merchant.account"), Optional.empty());

        assertThatCode(() -> engine.authorize(Optional.of(merchantActor), matching)).doesNotThrowAnyException();
        assertThatThrownBy(() -> engine.authorize(Optional.of(merchantActor), mismatched))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);
        assertThatThrownBy(() -> engine.authorize(Optional.of(merchantActor), missingResolved))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);

        assertThatCode(() -> engine.authorize(Optional.of(rootActor), mismatched)).doesNotThrowAnyException();
    }

    @Test
    void evaluatesResourceOwnershipChainForOwnedNotFoundAndUnresolvable() {
        AuthenticatedActor merchantOwner = actorWithContext(new AccessContext("a1", "merchant.account", "mer-9"));
        AuthenticatedActor locationOwner = actorWithContext(new AccessContext("a2", "inventory.fulfillment-location", "loc-1"));
        AuthenticatedActor otherMerchant = actorWithContext(new AccessContext("a3", "merchant.account", "mer-other"));
        AuthenticatedActor otherLocation = actorWithContext(new AccessContext("a4", "inventory.fulfillment-location", "loc-2"));
        AuthenticatedActor rootActor = actorWithContext(new AccessContext("a0", "global", "*"));

        ScopeRequirement zoneOneReq = resourceReq("inventory.zone", "zone-1");
        assertThatCode(() -> engine.authorize(Optional.of(merchantOwner), zoneOneReq)).doesNotThrowAnyException();
        assertThatCode(() -> engine.authorize(Optional.of(locationOwner), zoneOneReq)).doesNotThrowAnyException();
        assertThatCode(() -> engine.authorize(Optional.of(rootActor), zoneOneReq)).doesNotThrowAnyException();
        assertThatCode(() -> engine.authorize(Optional.of(rootActor), resourceReq("inventory.zone", "zone-orphan")))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> engine.authorize(Optional.of(otherMerchant), zoneOneReq))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);
        assertThatThrownBy(() -> engine.authorize(Optional.of(otherLocation), zoneOneReq))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);

        assertThatCode(() -> engine.authorize(Optional.of(otherMerchant), resourceReq("inventory.zone", "zone-missing")))
                .doesNotThrowAnyException();

        assertThatThrownBy(() -> engine.authorize(Optional.of(merchantOwner), resourceReq("inventory.zone", "zone-orphan")))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);
        assertThatThrownBy(() -> engine.authorize(Optional.of(merchantOwner), resourceReq("inventory.zone", "zone-null")))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);
        assertThatThrownBy(() -> engine.authorize(Optional.of(merchantOwner), resourceReq("inventory.unknown", "id-1")))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ScopeAuthorizationEngineTest::assertDeniedCode);
    }

    @Test
    void rejectsWhenActorScopeDoesNotImplyLeafOrResolverOmitsImpliedBinding() {
        AuthenticatedActor storefrontActor = actorWithContext(new AccessContext("a1", "merchant.storefront", "store-1"));
        AuthenticatedActor merchantOwner = actorWithContext(new AccessContext("a2", "merchant.account", "mer-9"));

        ScopeRequirement storefrontAllowedZoneReq = ScopeRequirement.withResource(
                Set.of("merchant.storefront", "inventory.fulfillment-location"),
                "inventory.zone",
                Optional.of("zone-1")
        );
        assertThatThrownBy(() -> engine.authorize(Optional.of(storefrontActor), storefrontAllowedZoneReq))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ex -> {
                    assertDeniedCode(ex);
                    assertThat(ex.getMessage()).contains("does not imply");
                });

        ScopeRequirement missingAncestorReq = resourceReq("inventory.zone", "zone-missing-ancestor");
        assertThatThrownBy(() -> engine.authorize(Optional.of(merchantOwner), missingAncestorReq))
                .isInstanceOf(ScopeAuthorizationException.class)
                .satisfies(ex -> {
                    assertDeniedCode(ex);
                    assertThat(ex.getMessage()).contains("omitted binding");
                });
    }

    @Test
    void rejectsDuplicateResolversForSameResourceType() {
        ScopeTargetResolver duplicate = new ScopeTargetResolver() {
            @Override
            public String resourceType() {
                return " INVENTORY.ZONE ";
            }

            @Override
            public ScopeTargetResolution resolve(String resourceId) {
                return new ScopeTargetResolution.NotFound();
            }
        };

        assertThatThrownBy(() -> new ScopeAuthorizationEngine(graph, List.of(zoneResolver, duplicate)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Duplicate ScopeTargetResolver");
    }

    private static ScopeRequirement resourceReq(String resourceType, String resourceId) {
        return ScopeRequirement.withResource(
                Set.of("inventory.fulfillment-location"),
                resourceType,
                Optional.ofNullable(resourceId)
        );
    }

    private static AuthenticatedActor actorWithContext(AccessContext accessContext) {
        return new AuthenticatedActor(
                "plat-1",
                "http://localhost:9000",
                "sub-1",
                "seller@grab.test",
                Set.of("MERCHANT_OWNER"),
                Set.of("INVENTORY_WRITE"),
                accessContext,
                1L
        );
    }

    private static void assertDeniedCode(Throwable throwable) {
        ScopeAuthorizationException domainEx = (ScopeAuthorizationException) throwable;
        assertThat(domainEx.getMessageSource().kind()).isEqualTo(ErrorCategory.FORBIDDEN);
        assertThat(domainEx.getMessageSource().code()).isEqualTo("sec.scope.denied");
    }
}
