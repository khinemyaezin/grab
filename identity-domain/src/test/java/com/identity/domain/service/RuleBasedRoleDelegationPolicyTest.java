package com.identity.domain.service;

import com.grab.framework.id.impl.CommonId;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.policy.RoleDelegationPolicy;
import com.identity.domain.policy.impl.RuleBasedRoleDelegationPolicy;
import com.identity.domain.port.outbound.RoleDelegationRuleRepository;
import com.identity.domain.port.outbound.RoleRepository;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class RuleBasedRoleDelegationPolicyTest {
    private final RoleDelegationRuleRepository rules = (delegators, delegated) ->
            delegators.contains("ROLE_A") && delegated.equals("ROLE_B");
    private final RoleRepository emptyRoles = new RoleRepository() {
        @Override
        public Optional<Role> findByCode(String code) {
            return Optional.empty();
        }

        @Override
        public Set<Role> findByCodes(Set<String> codes) {
            return Set.of();
        }

        @Override
        public Role save(Role role) {
            return role;
        }
    };
    private final RoleDelegationPolicy policy = new RuleBasedRoleDelegationPolicy(rules, emptyRoles);

    @Test
    void requireCanDelegate_withConfiguredRule_shouldAllowDelegation() {
        assertDoesNotThrow(() -> policy.requireCanDelegate(Set.of(" role_a "), " role_b "));
    }

    @Test
    void requireCanDelegate_withoutConfiguredRule_shouldDenyDelegation() {
        IdentityDomainValidationException exception = assertThrows(
                IdentityDomainValidationException.class,
                () -> policy.requireCanDelegate(Set.of("ROLE_A"), "ROLE_C")
        );

        assertInstanceOf(IdentityDomainError.AccessRoleDelegationForbidden.class,
                exception.getMessageSource());
    }

    @Test
    void requireCanDelegate_withoutActorRoles_shouldDenyDelegation() {
        assertThrows(
                IdentityDomainValidationException.class,
                () -> policy.requireCanDelegate(Set.of(), "ROLE_B")
        );
    }

    @Test
    void requireCanDelegate_withAuthoritySubsetAndInvitationWrite_shouldAllowDelegation() {
        Authority inviteWrite = Authority.create(new CommonId("auth-inv"), "ACCESS_INVITATION_WRITE", "identity", "Invite", null);
        Authority catalogRead = Authority.create(new CommonId("auth-cat"), "CATALOG_READ", "catalog", "Catalog Read", null);
        Authority platformOnly = Authority.create(new CommonId("auth-plat"), "PLATFORM_ADMIN_WRITE", "identity", "Platform", null);

        Role merchantAdmin = Role.createCustom(
                new CommonId("role-admin"), "MERCHANT_ADMIN", "Merchant Admin", null, Set.of(inviteWrite, catalogRead)
        );
        Role catalogViewer = Role.createCustom(
                new CommonId("role-viewer"), "CATALOG_VIEWER", "Catalog Viewer", null, Set.of(catalogRead)
        );
        Role platformAdmin = Role.createCustom(
                new CommonId("role-plat"), "PLATFORM_ADMIN", "Platform Admin", null, Set.of(platformOnly)
        );
        Map<String, Role> roleMap = Map.of(
                merchantAdmin.getCode(), merchantAdmin,
                catalogViewer.getCode(), catalogViewer,
                platformAdmin.getCode(), platformAdmin
        );
        RoleRepository roleRepository = new RoleRepository() {
            @Override
            public Optional<Role> findByCode(String code) {
                return Optional.ofNullable(roleMap.get(code));
            }

            @Override
            public Set<Role> findByCodes(Set<String> codes) {
                return codes.stream()
                        .map(roleMap::get)
                        .filter(role -> role != null)
                        .collect(Collectors.toSet());
            }

            @Override
            public Role save(Role role) {
                return role;
            }
        };
        RoleDelegationPolicy authorityAwarePolicy = new RuleBasedRoleDelegationPolicy(rules, roleRepository);

        assertDoesNotThrow(() -> authorityAwarePolicy.requireCanDelegate(Set.of("MERCHANT_ADMIN"), "CATALOG_VIEWER"));
        assertDoesNotThrow(() -> authorityAwarePolicy.requireCanDelegate(Set.of("MERCHANT_ADMIN"), "MERCHANT_ADMIN"));
        assertThrows(
                IdentityDomainValidationException.class,
                () -> authorityAwarePolicy.requireCanDelegate(Set.of("MERCHANT_ADMIN"), "PLATFORM_ADMIN")
        );
        assertThrows(
                IdentityDomainValidationException.class,
                () -> authorityAwarePolicy.requireCanDelegate(Set.of("CATALOG_VIEWER"), "CATALOG_VIEWER")
        );
    }
}
