package com.identity.adapter.persistence.adapter;

import com.grab.framework.support.PersistenceExecutor;
import com.identity.adapter.persistence.entity.RoleEntity;
import com.identity.adapter.persistence.repository.jpa.AuthorityJpaRepository;
import com.identity.adapter.persistence.repository.jpa.RoleJpaRepository;
import com.identity.application.model.read.RoleListView;
import com.identity.domain.enums.RoleKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class RoleQueryAdapterTest {

    private RoleJpaRepository roleJpaRepository;
    private RoleQueryAdapter adapter;

    @BeforeEach
    void setUp() {
        roleJpaRepository = mock(RoleJpaRepository.class);
        AuthorityJpaRepository authorityJpaRepository = mock(AuthorityJpaRepository.class);
        PersistenceExecutor executor = mock(PersistenceExecutor.class);
        when(executor.query(anyString(), any())).thenAnswer(inv -> {
            Supplier<?> supplier = inv.getArgument(1);
            return supplier.get();
        });
        adapter = new RoleQueryAdapter(roleJpaRepository, authorityJpaRepository, executor);
    }

    @Test
    void findAllByScopeIsNullOrScope_returnsAllMatchingRoleViewsWithoutDomainFiltering() {
        RoleEntity merchantAdmin = role("MERCHANT_ADMIN", RoleKind.SYSTEM, null, null, true, true);
        RoleEntity platformAdmin = role("PLATFORM_ADMIN", RoleKind.SYSTEM, null, null, true, true);
        RoleEntity cashier = role("CASHIER", RoleKind.CUSTOM, "merchant.account", "mer-1", true, true);

        when(roleJpaRepository.findAllByScopeKeyIsNullOrScopeKeyAndScopeId("merchant.account", "mer-1"))
                .thenReturn(List.of(merchantAdmin, platformAdmin, cashier));

        List<RoleListView> views = adapter.findAllByScopeIsNullOrScope("merchant.account", "mer-1");

        assertThat(views)
                .extracting(RoleListView::code)
                .containsExactly("MERCHANT_ADMIN", "PLATFORM_ADMIN", "CASHIER");
    }

    @Test
    void findAllByScopeIsNullOrScope_blankInputs_returnsEmpty() {
        assertThat(adapter.findAllByScopeIsNullOrScope(null, "mer-1")).isEmpty();
        assertThat(adapter.findAllByScopeIsNullOrScope("merchant.account", " ")).isEmpty();
        verifyNoInteractions(roleJpaRepository);
    }

    private static RoleEntity role(
            String code,
            RoleKind kind,
            String scopeKey,
            String scopeId,
            boolean active,
            boolean assignable
    ) {
        RoleEntity entity = new RoleEntity();
        entity.setUuid("uuid-" + code);
        entity.setCode(code);
        entity.setName(code);
        entity.setKind(kind);
        entity.setScopeKey(scopeKey);
        entity.setScopeId(scopeId);
        entity.setActive(active);
        entity.setAssignable(assignable);
        entity.setAuthorities(Set.of());
        return entity;
    }
}
