package com.identity.domain.aggregate;

import com.grab.framework.id.impl.CommonId;
import com.identity.domain.event.RoleAuthorityChangedEvent;
import com.identity.domain.event.RoleCreatedEvent;
import com.identity.domain.event.RoleDetailsUpdatedEvent;
import com.identity.domain.event.RoleStatusChangedEvent;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.valueobject.AccessScope;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleTest {

    @Test
    void create_withValidDetails_shouldCreateActiveRoleAndEmitEvent() {
        Role role = Role.createCustom(
                new CommonId("r1"),
                " seller ",
                " Seller ",
                "Marketplace seller",
                Set.of(authority("CATALOG_READ"))
        );

        assertEquals("SELLER", role.getCode());
        assertEquals("Seller", role.getName());
        RoleCreatedEvent event = assertInstanceOf(RoleCreatedEvent.class, role.getEvents().getFirst());
        assertEquals(Set.of("CATALOG_READ"), event.authorityCodes());
    }

    @Test
    void create_withInvalidCode_shouldRejectRole() {
        IdentityDomainValidationException exception = assertThrows(
                IdentityDomainValidationException.class,
                () -> Role.createCustom(
                        new CommonId("r1"),
                        "not valid",
                        "Seller",
                        null,
                        Set.of(authority("CATALOG_READ"))
                )
        );

        assertInstanceOf(IdentityDomainError.InvalidRoleCode.class, exception.getMessageSource());
    }

    @Test
    void deactivate_withActiveRole_shouldDeactivateAndEmitEvent() {
        Role role = hydratedRole(true);

        role.deactivate();

        assertFalse(role.isActive());
        RoleStatusChangedEvent event = assertInstanceOf(RoleStatusChangedEvent.class, role.getEvents().getFirst());
        assertFalse(event.active());
    }

    @Test
    void assignAuthority_withNewAuthority_shouldEmitEvent() {
        Role role = hydratedRole(true);

        role.assignAuthority(authority("CATALOG_READ"));

        assertEquals(Set.of("CATALOG_READ"), role.getAuthorities().stream()
                .map(Authority::getCode)
                .collect(Collectors.toSet()));
        RoleAuthorityChangedEvent event = assertInstanceOf(RoleAuthorityChangedEvent.class, role.getEvents().getFirst());
        assertEquals("CATALOG_READ", event.authorityCode());
        assertEquals(true, event.assigned());
    }

    @Test
    void assignAuthority_withExistingAuthority_shouldNotEmitEvent() {
        Role role = Role.rehydrate(
                new CommonId("r1"),
                "SELLER",
                "Seller",
                null,
                RoleKind.CUSTOM,
                true,
                true,
                Set.of(authority("CATALOG_READ"))
        );

        role.assignAuthority(authority("CATALOG_READ"));

        assertEquals(0, role.getEvents().size());
    }

    @Test
    void assignAuthority_withSystemRole_shouldRejectRuntimeMutation() {
        Role role = Role.rehydrate(
                new CommonId("r1"),
                "MERCHANT_OWNER",
                "Merchant Owner",
                null,
                RoleKind.SYSTEM,
                true,
                true,
                Set.of(authority("MERCHANT_PROFILE_READ"))
        );

        IdentityDomainValidationException exception = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.assignAuthority(authority("MERCHANT_PROFILE_WRITE"))
        );

        assertInstanceOf(
                IdentityDomainError.SystemRoleModificationForbidden.class,
                exception.getMessageSource()
        );
    }

    @Test
    void revokeAuthority_withLastCustomAuthority_shouldRejectEmptyRole() {
        Role role = hydratedRole(true);
        role.assignAuthority(authority("CATALOG_READ"));
        role.pullEvents();

        IdentityDomainValidationException exception = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.revokeAuthority(authority("CATALOG_READ"))
        );

        assertInstanceOf(IdentityDomainError.RoleAuthoritiesRequired.class, exception.getMessageSource());
    }

    @Test
    void rehydrate_systemRoleWithScope_shouldReject() {
        AccessScope scope = AccessScope.from("merchant.account", "mer-1");
        CommonId roleId = new CommonId("r1");
        Set<Authority> authorities = Set.of(authority("ROLE_READ"));
        IdentityDomainValidationException exception = assertThrows(
                IdentityDomainValidationException.class,
                () -> Role.rehydrate(
                        roleId,
                        "MERCHANT_ADMIN",
                        "Merchant Admin",
                        null,
                        RoleKind.SYSTEM,
                        true,
                        true,
                        scope,
                        authorities
                )
        );
        assertInstanceOf(IdentityDomainError.SystemRoleScopeForbidden.class, exception.getMessageSource());
    }

    @Test
    void scopedCustomRole_ownershipAndBatchUpdate_shouldEnforceInvariants() {
        AccessScope mer1 = AccessScope.from("merchant.account", "mer-1");
        AccessScope mer2 = AccessScope.from("merchant.account", "mer-2");
        CommonId roleId = new CommonId("r1");
        Set<Authority> initialAuthorities = Set.of(authority("CATALOG_READ"));
        Role role = Role.createCustom(
                roleId,
                "CASHIER",
                "Cashier",
                "Store cashier",
                mer1,
                initialAuthorities
        );
        assertTrue(role.isScoped());
        assertTrue(role.belongsTo(mer1));
        assertFalse(role.belongsTo(mer2));
        assertDoesNotThrow(() -> role.requireOwnedBy(mer1));
        assertDoesNotThrow(() -> role.requireAssignableTo(mer1));
        assertDoesNotThrow(() -> role.requireRemovable(false, false));

        IdentityDomainValidationException inUse = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.requireRemovable(true, false)
        );
        assertInstanceOf(IdentityDomainError.RoleInUse.class, inUse.getMessageSource());

        IdentityDomainValidationException pendingInvite = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.requireRemovable(false, true)
        );
        assertInstanceOf(IdentityDomainError.RoleInUse.class, pendingInvite.getMessageSource());

        IdentityDomainValidationException mismatch = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.requireOwnedBy(mer2)
        );
        assertInstanceOf(IdentityDomainError.RoleScopeMismatch.class, mismatch.getMessageSource());

        IdentityDomainValidationException assignMismatch = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.requireAssignableTo(mer2)
        );
        assertInstanceOf(IdentityDomainError.RoleScopeMismatch.class, assignMismatch.getMessageSource());

        role.pullEvents();
        Set<Authority> replacementAuthorities = Set.of(authority("INVENTORY_READ"));
        role.replaceAuthorities(replacementAuthorities);
        Set<String> updatedCodes = role.getAuthorities().stream()
                .map(Authority::getCode)
                .collect(Collectors.toSet());
        assertEquals(Set.of("INVENTORY_READ"), updatedCodes);
        assertEquals(2, role.getEvents().size());

        IdentityDomainValidationException emptyAuthorities = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.replaceAuthorities(Set.of())
        );
        assertInstanceOf(IdentityDomainError.RoleAuthoritiesRequired.class, emptyAuthorities.getMessageSource());
    }

    @Test
    void update_whenValidationFails_shouldRemainAtomicWithoutMutatingStateOrEmittingEvents() {
        AccessScope scope = AccessScope.from("merchant.account", "mer-1");
        Authority catalogRead = authority("CATALOG_READ");
        Authority inactiveAuthority = Authority.rehydrate(
                new CommonId("authority-INACTIVE"), "INACTIVE_AUTH", "identity", "Inactive", null, false
        );
        Role role = Role.createCustom(
                new CommonId("r1"),
                "CASHIER",
                "Cashier",
                "Original",
                scope,
                Set.of(catalogRead)
        );
        role.pullEvents();

        IdentityDomainValidationException invalidName = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.update("   ", "Changed", false, Set.of(catalogRead))
        );
        assertInstanceOf(IdentityDomainError.InvalidRoleName.class, invalidName.getMessageSource());
        assertEquals("Cashier", role.getName());
        assertEquals("Original", role.getDescription());
        assertTrue(role.isActive());
        assertEquals(0, role.getEvents().size());

        IdentityDomainValidationException inactiveError = assertThrows(
                IdentityDomainValidationException.class,
                () -> role.update("Senior Cashier", "Changed", false, Set.of(inactiveAuthority))
        );
        assertInstanceOf(IdentityDomainError.AuthoritiesUnavailable.class, inactiveError.getMessageSource());
        assertEquals("Cashier", role.getName());
        assertEquals("Original", role.getDescription());
        assertTrue(role.isActive());
        assertEquals(Set.of(catalogRead), role.getAuthorities());
        assertEquals(0, role.getEvents().size());
    }

    @Test
    void update_withValidChanges_shouldEmitConsistentSingleTimestampEvents() {
        AccessScope scope = AccessScope.from("merchant.account", "mer-1");
        Authority catalogRead = authority("CATALOG_READ");
        Authority inventoryWrite = authority("INVENTORY_WRITE");
        Role role = Role.createCustom(
                new CommonId("r1"),
                "CASHIER",
                "Cashier",
                "Original",
                scope,
                Set.of(catalogRead)
        );
        role.pullEvents();

        role.update("Senior Cashier", "Updated", false, Set.of(inventoryWrite));

        assertEquals("Senior Cashier", role.getName());
        assertEquals("Updated", role.getDescription());
        assertFalse(role.isActive());
        assertEquals(Set.of(inventoryWrite), role.getAuthorities());
        assertEquals(4, role.getEvents().size());
        RoleDetailsUpdatedEvent detailsEvent = assertInstanceOf(
                RoleDetailsUpdatedEvent.class,
                role.getEvents().get(0)
        );
        RoleStatusChangedEvent statusEvent = assertInstanceOf(
                RoleStatusChangedEvent.class,
                role.getEvents().get(1)
        );
        RoleAuthorityChangedEvent removedEvent = assertInstanceOf(
                RoleAuthorityChangedEvent.class,
                role.getEvents().get(2)
        );
        RoleAuthorityChangedEvent addedEvent = assertInstanceOf(
                RoleAuthorityChangedEvent.class,
                role.getEvents().get(3)
        );
        assertEquals(detailsEvent.occurredAt(), statusEvent.occurredAt());
        assertEquals(detailsEvent.occurredAt(), removedEvent.occurredAt());
        assertEquals(detailsEvent.occurredAt(), addedEvent.occurredAt());
    }

    private Role hydratedRole(boolean active) {
        return Role.rehydrate(new CommonId("r1"), "SELLER", "Seller", null, RoleKind.CUSTOM, active, true, Set.of());
    }

    private Authority authority(String code) {
        return Authority.rehydrate(new CommonId("authority-" + code), code, "identity", code, null, true);
    }
}
