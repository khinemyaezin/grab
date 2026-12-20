package com.identity.adapter.persistence.adapter;

import com.grab.framework.id.impl.CommonId;
import com.identity.adapter.persistence.entity.ScopeDisplayEntity;
import com.identity.adapter.persistence.repository.jpa.ScopeDisplayJpaRepository;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ScopeDisplayViewRepositoryAdapterTest {
    private final Map<String, ScopeDisplayEntity> stored = new HashMap<>();
    private int flushCount;
    private final ScopeDisplayJpaRepository displays = proxy();
    private final ScopeDisplayViewRepositoryAdapter adapter = new ScopeDisplayViewRepositoryAdapter(
            displays, new IdentityPersistenceExecutor());

    @Test
    void update_missingProjection_insertsSnapshotWithCompositeKeyAndRevision() {
        adapter.update("merchant.account", new CommonId("merchant-1"), "Shop", null, 1L);

        ScopeDisplayEntity saved = stored.get(key("merchant.account", "merchant-1"));
        assertThat(saved).isNotNull();
        assertThat(saved.getScopeKey()).isEqualTo("merchant.account");
        assertThat(saved.getScopeId()).isEqualTo("merchant-1");
        assertThat(saved.getTitle()).isEqualTo("Shop");
        assertThat(saved.getSubtitle()).isNull();
        assertThat(saved.getSourceRevision()).isEqualTo(1L);
        assertThat(flushCount).isEqualTo(1);
    }

    @Test
    void update_existingProjection_updatesTitleSubtitleAndRevision() {
        stored.put(key("merchant.storefront", "store-1"), entity("merchant.storefront", "store-1", "Current", "old-slug", 1L));

        adapter.update("merchant.storefront", new CommonId("store-1"), "New", "new-slug", 2L);

        ScopeDisplayEntity saved = stored.get(key("merchant.storefront", "store-1"));
        assertThat(saved.getTitle()).isEqualTo("New");
        assertThat(saved.getSubtitle()).isEqualTo("new-slug");
        assertThat(saved.getSourceRevision()).isEqualTo(2L);
        assertThat(flushCount).isEqualTo(1);
    }

    @Test
    void update_staleRevision_ignoresOutOfOrderUpdate() {
        stored.put(key("merchant.account", "merchant-1"), entity("merchant.account", "merchant-1", "Latest", null, 3L));

        adapter.update("merchant.account", new CommonId("merchant-1"), "Stale", null, 2L);

        ScopeDisplayEntity saved = stored.get(key("merchant.account", "merchant-1"));
        assertThat(saved.getTitle()).isEqualTo("Latest");
        assertThat(saved.getSourceRevision()).isEqualTo(3L);
        assertThat(flushCount).isZero();
    }

    @Test
    void update_sameScopeIdWithDifferentScopeKeys_keepsSeparateSnapshots() {
        adapter.update("merchant.account", new CommonId("shared-1"), "Merchant", null, 1L);
        adapter.update("merchant.storefront", new CommonId("shared-1"), "Storefront", "store-slug", 1L);

        ScopeDisplayEntity account = stored.get(key("merchant.account", "shared-1"));
        ScopeDisplayEntity storefront = stored.get(key("merchant.storefront", "shared-1"));
        assertThat(account.getTitle()).isEqualTo("Merchant");
        assertThat(storefront.getTitle()).isEqualTo("Storefront");
        assertThat(storefront.getSubtitle()).isEqualTo("store-slug");
        assertThat(flushCount).isEqualTo(2);
    }

    private ScopeDisplayEntity entity(String scopeKey, String scopeId, String title, String subtitle, Long revision) {
        ScopeDisplayEntity entity = new ScopeDisplayEntity();
        entity.setScopeKey(scopeKey);
        entity.setScopeId(scopeId);
        entity.setTitle(title);
        entity.setSubtitle(subtitle);
        entity.setSourceRevision(revision);
        return entity;
    }

    private String key(String scopeKey, String scopeId) {
        return scopeKey + "::" + scopeId;
    }

    private ScopeDisplayJpaRepository proxy() {
        Object repository = Proxy.newProxyInstance(ScopeDisplayJpaRepository.class.getClassLoader(),
                new Class<?>[]{ScopeDisplayJpaRepository.class}, (instance, method, arguments) -> {
                    if (method.getName().equals("findByScopeKeyAndScopeId")) {
                        String scopeKey = (String) arguments[0];
                        String scopeId = (String) arguments[1];
                        return Optional.ofNullable(stored.get(key(scopeKey, scopeId)));
                    }
                    if (method.getName().equals("saveAndFlush")) {
                        ScopeDisplayEntity saved = (ScopeDisplayEntity) arguments[0];
                        stored.put(key(saved.getScopeKey(), saved.getScopeId()), saved);
                        flushCount++;
                        return saved;
                    }
                    return null;
                });
        return ScopeDisplayJpaRepository.class.cast(repository);
    }
}
