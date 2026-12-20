package com.identity.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.framework.id.impl.CommonId;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.CreateRoleCommand;
import com.identity.application.model.write.RemoveRoleCommand;
import com.identity.application.model.write.RoleResult;
import com.identity.application.model.write.UpdateRoleCommand;
import com.identity.domain.aggregate.Authority;
import com.identity.domain.aggregate.Role;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.AccessInvitationRepository;
import com.identity.domain.port.outbound.AuthorityRepository;
import com.identity.domain.port.outbound.RoleRepository;
import com.identity.domain.service.RoleCatalogDomainService;
import com.identity.domain.valueobject.AccessScope;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ScopedRoleCrudServicesTest {

    private static final AccessScope MER_1 = AccessScope.from("merchant.account", "mer-1");
    private static final AccessScope MER_2 = AccessScope.from("merchant.account", "mer-2");

    private InMemoryRoleRepository roleRepository;
    private AccessAssignmentRepository accessAssignmentRepository;
    private AccessInvitationRepository accessInvitationRepository;
    private CreateRoleService createRoleService;
    private UpdateRoleService updateRoleService;
    private RemoveRoleService removeRoleService;

    @BeforeEach
    void setUp() {
        roleRepository = new InMemoryRoleRepository();
        accessAssignmentRepository = mock(AccessAssignmentRepository.class);
        accessInvitationRepository = mock(AccessInvitationRepository.class);

        Authority catalogRead = Authority.rehydrate(
                new CommonId("auth-1"), "CATALOG_READ", "catalog", "Catalog Read", null, true
        );
        Authority inventoryWrite = Authority.rehydrate(
                new CommonId("auth-2"), "INVENTORY_WRITE", "inventory", "Inventory Write", null, true
        );
        Map<String, Authority> authorities = Map.of(
                catalogRead.getCode(), catalogRead,
                inventoryWrite.getCode(), inventoryWrite
        );
        AuthorityRepository authorityRepository = new AuthorityRepository() {
            @Override
            public Set<Authority> findActiveByCodes(Set<String> codes) {
                return codes.stream()
                        .map(authorities::get)
                        .filter(a -> a != null && a.isActive())
                        .collect(Collectors.toSet());
            }

            @Override
            public void upsertAll(List<Authority> items) {
            }
        };

        IdGenerator ids = new IdGenerator() {
            @Override
            public Id generateId() {
                String randomValue = UUID.randomUUID().toString();
                return new CommonId("role-" + randomValue);
            }

            @Override
            public Id convertIdFrom(String id) {
                return new CommonId(id);
            }
        };

        RoleCatalogDomainService roleCatalogService = new RoleCatalogDomainService();
        createRoleService = new CreateRoleService(roleRepository, authorityRepository, roleCatalogService, ids);
        updateRoleService = new UpdateRoleService(roleRepository, authorityRepository, roleCatalogService);
        removeRoleService = new RemoveRoleService(
                roleRepository,
                accessAssignmentRepository,
                accessInvitationRepository,
                roleCatalogService
        );
    }

    @Test
    void createRole_sameCodeAcrossDistinctScopes_allowsBothAndRejectsSameScopeDuplicate() {
        CreateRoleCommand mer1Command = new CreateRoleCommand(
                "CASHIER", "Cashier", "Front desk", MER_1, Set.of("CATALOG_READ")
        );
        CreateRoleCommand mer2Command = new CreateRoleCommand(
                "CASHIER", "Cashier", "Branch 2", MER_2, Set.of("CATALOG_READ")
        );
        RoleResult mer1Cashier = createRoleService.execute(mer1Command);
        RoleResult mer2Cashier = createRoleService.execute(mer2Command);

        assertThat(mer1Cashier.scopeKey()).isEqualTo("merchant.account");
        assertThat(mer1Cashier.scopeId()).isEqualTo("mer-1");
        assertThat(mer2Cashier.scopeId()).isEqualTo("mer-2");

        CreateRoleCommand duplicateCommand = new CreateRoleCommand(
                "CASHIER", "Duplicate", null, MER_1, Set.of("CATALOG_READ")
        );
        assertThatThrownBy(() -> createRoleService.execute(duplicateCommand))
                .isInstanceOf(IdentityServiceException.class)
                .satisfies(ex -> assertThat(((IdentityServiceException) ex).getMessageSource())
                        .isInstanceOf(IdentityServiceError.RoleExists.class));
    }

    @Test
    void updateRole_validBatchPayload_updatesFieldsAndRejectsCrossScope() {
        CreateRoleCommand createCommand = new CreateRoleCommand(
                "CASHIER", "Cashier", "Old", MER_1, Set.of("CATALOG_READ")
        );
        createRoleService.execute(createCommand);

        UpdateRoleCommand updateCommand = new UpdateRoleCommand(
                "CASHIER", MER_1, "Senior Cashier", "Updated desc", false, Set.of("INVENTORY_WRITE")
        );
        RoleResult updated = updateRoleService.execute(updateCommand);

        assertThat(updated.name()).isEqualTo("Senior Cashier");
        assertThat(updated.description()).isEqualTo("Updated desc");
        assertThat(updated.active()).isFalse();
        assertThat(updated.authorities()).containsExactly("INVENTORY_WRITE");

        UpdateRoleCommand crossScopeCommand = new UpdateRoleCommand(
                "CASHIER", MER_2, "Hijack", null, true, Set.of("CATALOG_READ")
        );
        assertThatThrownBy(() -> updateRoleService.execute(crossScopeCommand))
                .isInstanceOf(IdentityServiceException.class)
                .satisfies(ex -> assertThat(((IdentityServiceException) ex).getMessageSource())
                        .isInstanceOf(IdentityServiceError.RoleNotFound.class));
    }

    @Test
    void removeRole_activeOrPendingUsage_rejectsWithRoleInUseAndHardDeletesWhenUnused() {
        CreateRoleCommand createCommand = new CreateRoleCommand(
                "CASHIER", "Cashier", "Temp", MER_1, Set.of("CATALOG_READ")
        );
        createRoleService.execute(createCommand);
        Role systemRole = Role.rehydrate(
                new CommonId("sys-1"),
                "MERCHANT_ADMIN",
                "Merchant Admin",
                null,
                RoleKind.SYSTEM,
                true,
                true,
                null,
                Set.of()
        );
        roleRepository.save(systemRole);

        when(accessAssignmentRepository.existsActiveByRoleId(any())).thenReturn(true);
        RemoveRoleCommand removeCashier = new RemoveRoleCommand("CASHIER", MER_1);
        assertThatThrownBy(() -> removeRoleService.execute(removeCashier))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.RoleInUse.class));

        when(accessAssignmentRepository.existsActiveByRoleId(any())).thenReturn(false);
        when(accessInvitationRepository.existsPendingByRoleId(any())).thenReturn(true);
        assertThatThrownBy(() -> removeRoleService.execute(removeCashier))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.RoleInUse.class));

        RemoveRoleCommand removeSystem = new RemoveRoleCommand("MERCHANT_ADMIN", null);
        assertThatThrownBy(() -> removeRoleService.execute(removeSystem))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.SystemRoleModificationForbidden.class));

        RemoveRoleCommand removeSystemViaMerchantScope = new RemoveRoleCommand("MERCHANT_ADMIN", MER_1);
        assertThatThrownBy(() -> removeRoleService.execute(removeSystemViaMerchantScope))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.SystemRoleModificationForbidden.class));

        UpdateRoleCommand updateSystemViaMerchantScope = new UpdateRoleCommand(
                "MERCHANT_ADMIN", MER_1, "Hijack Admin", null, true, Set.of("CATALOG_READ")
        );
        assertThatThrownBy(() -> updateRoleService.execute(updateSystemViaMerchantScope))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.SystemRoleModificationForbidden.class));

        Role declaredSystemRole = Role.rehydrate(
                new CommonId("sys-2"),
                "STORE_SUPERVISOR",
                "Store Supervisor",
                null,
                RoleKind.SYSTEM,
                true,
                true,
                null,
                Set.of()
        );
        roleRepository.save(declaredSystemRole);
        CreateRoleCommand shadowSystemRole = new CreateRoleCommand(
                "STORE_SUPERVISOR", "Shadow", null, MER_1, Set.of("CATALOG_READ")
        );
        assertThatThrownBy(() -> createRoleService.execute(shadowSystemRole))
                .isInstanceOf(IdentityDomainValidationException.class)
                .satisfies(ex -> assertThat(((IdentityDomainValidationException) ex).getMessageSource())
                        .isInstanceOf(IdentityDomainError.SystemRoleModificationForbidden.class));

        when(accessInvitationRepository.existsPendingByRoleId(any())).thenReturn(false);
        removeRoleService.execute(removeCashier);

        assertThat(roleRepository.findByCodeAndScope("CASHIER", MER_1)).isEmpty();
        verify(accessAssignmentRepository).detachInactiveByRoleId(any());
        verify(accessInvitationRepository).detachNonPendingByRoleId(any());
    }

    private static final class InMemoryRoleRepository implements RoleRepository {
        private final Map<RoleKey, Role> store = new HashMap<>();

        @Override
        public Optional<Role> findByUuid(Id id) {
            return store.values().stream()
                    .filter(r -> r.getId().equals(id))
                    .findFirst();
        }

        @Override
        public Optional<Role> findByCode(String code) {
            RoleKey key = new RoleKey(code, null);
            return Optional.ofNullable(store.get(key));
        }

        @Override
        public Set<Role> findByCodes(Set<String> codes) {
            return codes.stream()
                    .map(code -> store.get(new RoleKey(code, null)))
                    .filter(r -> r != null)
                    .collect(Collectors.toSet());
        }

        @Override
        public Optional<Role> findByCodeAndScope(String code, AccessScope scope) {
            RoleKey key = new RoleKey(code, scope);
            return Optional.ofNullable(store.get(key));
        }

        @Override
        public Role save(Role role) {
            RoleKey key = new RoleKey(role.getCode(), role.getScope());
            store.put(key, role);
            return role;
        }

        @Override
        public void delete(Role role) {
            RoleKey key = new RoleKey(role.getCode(), role.getScope());
            store.remove(key);
        }

        private record RoleKey(String code, AccessScope scope) {}
    }
}
