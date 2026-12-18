package com.identity.adapter.persistence.specification.jpa;

import com.identity.adapter.persistence.entity.AuthorityEntity;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.repository.jpa.AuthorityJpaRepository;
import com.identity.adapter.persistence.repository.jpa.RoleJpaRepository;
import com.identity.adapter.persistence.repository.jpa.config.RepositoryTestConfig;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.domain.enums.RoleKind;
import com.identity.domain.valueobject.AccessScope;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class RoleSearchSpecificationTest extends RepositoryTestConfig {

    @Autowired
    private RoleJpaRepository roleJpaRepository;

    @Autowired
    private AuthorityJpaRepository authorityJpaRepository;

    @Autowired
    private EntityManager entityManager;

    @BeforeEach
    void setUp() {
        roleJpaRepository.deleteAll();
        authorityJpaRepository.deleteAll();

        AuthorityEntity catalogRead = authority("auth-catalog-read", "CATALOG_READ", "catalog", "Catalog Read");
        AuthorityEntity inventoryRead = authority("auth-inventory-read", "INVENTORY_READ", "inventory", "Inventory Read");
        AuthorityEntity platformAdmin = authority("auth-platform-admin", "PLATFORM_SUPER", "identity", "Platform Super");
        authorityJpaRepository.saveAll(List.of(catalogRead, inventoryRead, platformAdmin));

        RoleEntity platformSystemRole = role(
                "uuid-platform-admin", "PLATFORM_ADMIN", "Platform Admin",
                RoleKind.SYSTEM, true, true, Set.of(platformAdmin)
        );
        RoleEntity merchantAdmin = role(
                "uuid-merchant-admin", "MERCHANT_ADMIN", "Merchant Admin",
                RoleKind.SYSTEM, true, true, Set.of(catalogRead, inventoryRead)
        );
        RoleEntity catalogEditor = role(
                "uuid-catalog-editor", "CATALOG_EDITOR", "Catalog Editor",
                RoleKind.CUSTOM, true, true, Set.of(catalogRead)
        );
        RoleEntity catalogAndInventory = role(
                "uuid-ops-lead", "OPS_LEAD", "Operations_100% Lead",
                RoleKind.CUSTOM, true, false, Set.of(catalogRead, inventoryRead)
        );
        RoleEntity mixedCustom = role(
                "uuid-mixed-custom", "MIXED_CUSTOM", "Mixed Custom",
                RoleKind.CUSTOM, false, true, Set.of(catalogRead, platformAdmin)
        );
        RoleEntity emptyCustom = role(
                "uuid-empty-custom", "EMPTY_CUSTOM", "Empty Custom",
                RoleKind.CUSTOM, true, true, Set.of()
        );

        roleJpaRepository.saveAll(List.of(
                platformSystemRole,
                merchantAdmin,
                catalogEditor,
                catalogAndInventory,
                mixedCustom,
                emptyCustom
        ));
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void emptyCriteriaReturnsAllRoles() {
        Page<RoleEntity> page = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(RoleSearchCriteria.empty()),
                PageRequest.of(0, 10)
        );

        assertThat(page.getTotalElements()).isEqualTo(6);
        assertThat(page.getContent()).hasSize(6);
    }

    @Test
    void queryMatchesNameOrCodeCaseInsensitivelyAndEscapesLikeWildcards() {
        Page<RoleEntity> byName = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(RoleSearchCriteria.byQuery("catalog")),
                PageRequest.of(0, 10)
        );
        assertThat(byName.getContent()).extracting(RoleEntity::getCode).containsExactly("CATALOG_EDITOR");

        Page<RoleEntity> byCode = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(RoleSearchCriteria.byQuery("ops_lead")),
                PageRequest.of(0, 10)
        );
        assertThat(byCode.getContent()).extracting(RoleEntity::getCode).containsExactly("OPS_LEAD");

        Page<RoleEntity> literalPercent = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(RoleSearchCriteria.byQuery("100%")),
                PageRequest.of(0, 10)
        );
        assertThat(literalPercent.getContent()).extracting(RoleEntity::getCode).containsExactly("OPS_LEAD");
    }

    @Test
    void filtersByCodeKindActiveAndAssignableAttributes() {
        RoleSearchCriteria exactCode = new RoleSearchCriteria(null, "merchant_admin", null, null, null, null, null, false);
        assertThat(roleJpaRepository.findAll(RoleSearchSpecification.fromCriteria(exactCode)))
                .extracting(RoleEntity::getCode)
                .containsExactly("MERCHANT_ADMIN");

        RoleSearchCriteria systemOnly = new RoleSearchCriteria(null, null, RoleKind.SYSTEM, null, null, null, null, false);
        assertThat(roleJpaRepository.findAll(RoleSearchSpecification.fromCriteria(systemOnly)))
                .extracting(RoleEntity::getCode)
                .containsExactlyInAnyOrder("PLATFORM_ADMIN", "MERCHANT_ADMIN");

        RoleSearchCriteria inactiveOnly = new RoleSearchCriteria(null, null, null, false, null, null, null, false);
        assertThat(roleJpaRepository.findAll(RoleSearchSpecification.fromCriteria(inactiveOnly)))
                .extracting(RoleEntity::getCode)
                .containsExactly("MIXED_CUSTOM");

        RoleSearchCriteria nonAssignable = new RoleSearchCriteria(null, null, null, true, false, null, null, false);
        assertThat(roleJpaRepository.findAll(RoleSearchSpecification.fromCriteria(nonAssignable)))
                .extracting(RoleEntity::getCode)
                .containsExactly("OPS_LEAD");
    }

    @Test
    void authorityCodeFiltersWithoutDuplicatingPaginatedRows() {
        RoleSearchCriteria criteria = new RoleSearchCriteria(null, null, null, null, null, "catalog_read", null, false);
        Page<RoleEntity> page = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(criteria),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "code"))
        );

        assertThat(page.getTotalElements()).isEqualTo(4);
        assertThat(page.getContent())
                .extracting(RoleEntity::getCode)
                .containsExactly("CATALOG_EDITOR", "MERCHANT_ADMIN", "MIXED_CUSTOM", "OPS_LEAD");
    }

    @Test
    void combinesMultipleAttributesWithPagination() {
        RoleSearchCriteria criteria = new RoleSearchCriteria(
                null,
                null,
                RoleKind.CUSTOM,
                true,
                true,
                "CATALOG_READ",
                null,
                false
        );

        Page<RoleEntity> page = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(criteria),
                PageRequest.of(0, 10)
        );

        assertThat(page.getTotalElements()).isEqualTo(1);
        assertThat(page.getContent()).extracting(RoleEntity::getCode).containsExactly("CATALOG_EDITOR");
    }

    @Test
    void forScope_supportsExactScopeAndScopeOrUnscopedQueries() {
        RoleEntity mer1Cashier = role(
                "uuid-mer1-cashier", "CASHIER", "Mer1 Cashier",
                RoleKind.CUSTOM, true, true, Set.of()
        );
        mer1Cashier.setScopeKey("merchant.account");
        mer1Cashier.setScopeId("mer-1");

        RoleEntity mer2Cashier = role(
                "uuid-mer2-cashier", "CASHIER", "Mer2 Cashier",
                RoleKind.CUSTOM, true, true, Set.of()
        );
        mer2Cashier.setScopeKey("merchant.account");
        mer2Cashier.setScopeId("mer-2");

        roleJpaRepository.saveAll(List.of(mer1Cashier, mer2Cashier));
        entityManager.flush();
        entityManager.clear();

        AccessScope mer1Scope = AccessScope.from("merchant.account", "mer-1");
        RoleSearchCriteria exactScope = new RoleSearchCriteria(
                null, null, null, null, null, null, mer1Scope, false
        );
        Page<RoleEntity> exactPage = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(exactScope),
                PageRequest.of(0, 10, Sort.by(Sort.Direction.ASC, "code"))
        );
        assertThat(exactPage.getContent())
                .extracting(RoleEntity::getUuid)
                .containsExactly("uuid-mer1-cashier");

        RoleSearchCriteria scopeOrUnscoped = new RoleSearchCriteria(
                null, null, null, null, null, null, mer1Scope, true
        );
        Page<RoleEntity> combinedPage = roleJpaRepository.findAll(
                RoleSearchSpecification.fromCriteria(scopeOrUnscoped),
                PageRequest.of(0, 20, Sort.by(Sort.Direction.ASC, "code"))
        );
        assertThat(combinedPage.getContent())
                .extracting(RoleEntity::getUuid)
                .contains("uuid-mer1-cashier", "uuid-merchant-admin")
                .doesNotContain("uuid-mer2-cashier");
    }

    private static AuthorityEntity authority(String uuid, String code, String category, String name) {
        AuthorityEntity entity = new AuthorityEntity();
        entity.setUuid(uuid);
        entity.setCode(code);
        entity.setCategory(category);
        entity.setOwnerKey(category);
        entity.setSourceRevision(1);
        entity.setName(name);
        entity.setActive(true);
        return entity;
    }

    private static RoleEntity role(
            String uuid,
            String code,
            String name,
            RoleKind kind,
            boolean active,
            boolean assignable,
            Set<AuthorityEntity> authorities
    ) {
        RoleEntity entity = new RoleEntity();
        entity.setUuid(uuid);
        entity.setCode(code);
        entity.setName(name);
        entity.setKind(kind);
        entity.setActive(active);
        entity.setAssignable(assignable);
        entity.setAuthorities(authorities);
        return entity;
    }
}
