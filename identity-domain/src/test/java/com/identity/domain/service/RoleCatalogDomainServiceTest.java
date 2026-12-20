package com.identity.domain.service;

import com.grab.framework.id.impl.CommonId;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.valueobject.AccessScope;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RoleCatalogDomainServiceTest {

    private final RoleCatalogDomainService service = new RoleCatalogDomainService();

    @Test
    void createCustomRole_withReservedOrExistingSystemRoleCode_shouldReject() {
        Authority read = Authority.rehydrate(new CommonId("a1"), "CATALOG_READ", "catalog", "Read", null, true);
        assertThatThrownBy(() -> service.createCustomRole(
                new CommonId("r1"),
                "merchant_admin",
                "Fake Admin",
                null,
                AccessScope.from("merchant.account", "mer-1"),
                Set.of("CATALOG_READ"),
                Set.of(read),
                Optional.empty()
        ))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.SystemRoleModificationForbidden.class));
    }

    @Test
    void requireActiveAuthorities_withInactiveOrMissingCode_shouldRejectWithAuthoritiesUnavailable() {
        Authority inactive = Authority.rehydrate(new CommonId("a1"), "CATALOG_READ", "catalog", "Read", null, false);
        assertThatThrownBy(() -> service.requireActiveAuthorities(Set.of("CATALOG_READ", "MISSING"), Set.of(inactive)))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.AuthoritiesUnavailable.class));
    }

    @Test
    void resolveAssignableRole_prefersScopedRoleAndRejectsOtherScope() {
        AccessScope mer1 = AccessScope.from("merchant.account", "mer-1");
        AccessScope mer2 = AccessScope.from("merchant.account", "mer-2");
        Authority read = Authority.rehydrate(new CommonId("a1"), "CATALOG_READ", "catalog", "Read", null, true);
        Role scoped = Role.createCustom(new CommonId("r1"), "CASHIER", "Cashier", null, mer1, Set.of(read));
        Role system = Role.rehydrate(
                new CommonId("s1"), "MERCHANT_ADMIN", "Admin", null, RoleKind.SYSTEM, true, true, null, Set.of(read)
        );

        assertThat(service.resolveAssignableRole(mer1, Optional.of(scoped), Optional.of(system))).isSameAs(scoped);
        assertThat(service.resolveAssignableRole(mer1, Optional.empty(), Optional.of(system))).isSameAs(system);
        assertThatThrownBy(() -> service.resolveAssignableRole(mer2, Optional.of(scoped), Optional.empty()))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.RoleScopeMismatch.class));
    }
}
