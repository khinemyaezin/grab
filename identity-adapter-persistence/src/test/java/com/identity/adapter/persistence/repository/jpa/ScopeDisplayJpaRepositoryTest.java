package com.identity.adapter.persistence.repository.jpa;

import com.identity.adapter.persistence.entity.ScopeDisplayEntity;
import com.identity.application.model.read.ScopeDisplayView;
import com.identity.adapter.persistence.repository.jpa.config.RepositoryTestConfig;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ScopeDisplayJpaRepositoryTest extends RepositoryTestConfig {
    @Autowired
    private ScopeDisplayJpaRepository displays;

    @Autowired
    private EntityManager entityManager;

    @Test
    void findDisplays_bulkLoadsSnapshotsWithCompositeKeysAndNullableSubtitle() {
        displays.saveAndFlush(display("merchant.account", "shared-1", "Merchant", null));
        displays.saveAndFlush(display("merchant.storefront", "shared-1", "Store", "store-slug"));
        displays.saveAndFlush(display("inventory.fulfillment-location", "loc-1", "Warehouse", "WH-01"));
        entityManager.clear();

        List<ScopeDisplayView> result = displays.findDisplays(
                List.of("shared-1", "loc-1"));

        assertThat(result).containsExactlyInAnyOrder(
                new ScopeDisplayView("merchant.account", "shared-1", "Merchant", null),
                new ScopeDisplayView("merchant.storefront", "shared-1", "Store", "store-slug"),
                new ScopeDisplayView("inventory.fulfillment-location", "loc-1", "Warehouse", "WH-01"));
    }

    @Test
    void findByScopeKeyAndScopeId_returnsMatchingEntity() {
        displays.saveAndFlush(display("merchant.account", "merchant-2", "Another Merchant", null));
        entityManager.clear();

        assertThat(displays.findByScopeKeyAndScopeId("merchant.account", "merchant-2")).isPresent()
                .hasValueSatisfying(entity -> assertThat(entity.getTitle()).isEqualTo("Another Merchant"));
        assertThat(displays.findByScopeKeyAndScopeId("merchant.storefront", "merchant-2")).isEmpty();
    }

    private ScopeDisplayEntity display(String scopeKey, String scopeId, String title, String subtitle) {
        ScopeDisplayEntity entity = new ScopeDisplayEntity();
        entity.setScopeKey(scopeKey);
        entity.setScopeId(scopeId);
        entity.setTitle(title);
        entity.setSubtitle(subtitle);
        return entity;
    }
}
