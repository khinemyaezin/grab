package com.grab.service.account.merchant.internal.adapter.outbound;

import com.grab.framework.cqrs.query.QueryBus;
import com.identity.application.model.read.ListRolesByScopeQuery;
import com.identity.application.model.read.ListRolesResult;
import com.merchant.application.port.outbound.MerchantRoleDirectoryPort.RoleDirectoryEntry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MerchantRoleDirectoryAdapterTest {

    private QueryBus queryBus;
    private MerchantRoleDirectoryAdapter adapter;

    @BeforeEach
    void setUp() {
        queryBus = mock(QueryBus.class);
        adapter = new MerchantRoleDirectoryAdapter(queryBus);
    }

    @Test
    void findRolesByScope_dispatchesListRolesByScopeQueryAndMapsEntries() {
        ListRolesResult systemRole = new ListRolesResult(
                "MERCHANT_ADMIN", "Merchant Admin", null, "SYSTEM", true, true,
                Set.of("CATALOG_READ"), null, null
        );
        ListRolesResult customRole = new ListRolesResult(
                "CASHIER", "Cashier", "Handles POS", "CUSTOM", true, true,
                Set.of("CATALOG_READ"), "merchant.account", "mer-1"
        );
        when(queryBus.dispatch(any(ListRolesByScopeQuery.class))).thenReturn(List.of(systemRole, customRole));

        List<RoleDirectoryEntry> found = adapter.findRolesByScope("merchant.account", "mer-1");

        assertThat(found).containsExactly(
                new RoleDirectoryEntry("MERCHANT_ADMIN", "SYSTEM", true, true, null, null),
                new RoleDirectoryEntry("CASHIER", "CUSTOM", true, true, "merchant.account", "mer-1")
        );
        ArgumentCaptor<ListRolesByScopeQuery> captor = ArgumentCaptor.forClass(ListRolesByScopeQuery.class);
        verify(queryBus).dispatch(captor.capture());
        assertThat(captor.getValue().scopeKey()).isEqualTo("merchant.account");
        assertThat(captor.getValue().scopeId()).isEqualTo("mer-1");
    }

    @Test
    void findRolesByScope_whenEmpty_returnsEmptyList() {
        when(queryBus.dispatch(any(ListRolesByScopeQuery.class))).thenReturn(List.of());

        assertThat(adapter.findRolesByScope("merchant.account", "mer-1")).isEmpty();
    }
}
