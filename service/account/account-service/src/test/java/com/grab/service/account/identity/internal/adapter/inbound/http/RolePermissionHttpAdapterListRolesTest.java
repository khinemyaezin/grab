package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.CreateRoleHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListAssignableAuthoritiesHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListRolesHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.RemoveRoleHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.SearchRolesHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.UpdateRoleHttpMapper;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.grab.service.contract.http.account.identity.RolePageHttpResponse;
import com.identity.application.model.read.ListRolesQuery;
import com.identity.application.model.read.ListRolesResult;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.domain.enums.RoleKind;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RolePermissionHttpAdapterListRolesTest {

    private QueryBus queryBus;
    private RolePermissionHttpAdapter adapter;

    @BeforeEach
    void setUp() {
        CommandBus commandBus = mock(CommandBus.class);
        queryBus = mock(QueryBus.class);
        ListRolesHttpMapper listRolesMapper = new ListRolesHttpMapper() {
            @Override
            public RoleItemHttpResponse toResponse(ListRolesResult result) {
                return new RoleItemHttpResponse(
                        result.code(),
                        result.name(),
                        result.description(),
                        result.kind(),
                        result.active(),
                        result.assignable(),
                        result.authorities()
                );
            }
        };
        adapter = new RolePermissionHttpAdapter(
                commandBus,
                queryBus,
                mock(CreateRoleHttpMapper.class),
                mock(UpdateRoleHttpMapper.class),
                mock(RemoveRoleHttpMapper.class),
                listRolesMapper,
                mock(SearchRolesHttpMapper.class),
                mock(ListAssignableAuthoritiesHttpMapper.class)
        );
    }

    @Test
    void listRolesForwardsQueryParamsAndPaginationDirectlyToQueryBus() {
        List<ListRolesResult> pageContent = List.of(
                new ListRolesResult("CATALOG_EDITOR", "Catalog Editor", "Catalog", "CUSTOM", true, true, Set.of("CATALOG_READ"), null, null)
        );
        when(queryBus.dispatch(any(ListRolesQuery.class)))
                .thenReturn(new PageImpl<>(pageContent, PageRequest.of(1, 5), 11));

        ResponseEntity<RolePageHttpResponse> response = adapter.listRoles(
                "catalog",
                null,
                RoleKind.CUSTOM,
                true,
                true,
                "CATALOG_READ",
                1,
                5
        );

        assertThat(response.getBody()).isNotNull();
        assertThat(response.getBody().totalElements()).isEqualTo(11L);
        assertThat(response.getBody().page()).isEqualTo(1);
        assertThat(response.getBody().size()).isEqualTo(5);
        assertThat(response.getBody().content())
                .extracting(RoleItemHttpResponse::code)
                .containsExactly("CATALOG_EDITOR");

        ArgumentCaptor<ListRolesQuery> captor = ArgumentCaptor.forClass(ListRolesQuery.class);
        verify(queryBus).dispatch(captor.capture());

        ListRolesQuery dispatched = captor.getValue();
        assertThat(dispatched.pageable()).isEqualTo(PageRequest.of(1, 5));

        RoleSearchCriteria criteria = dispatched.criteria();
        assertThat(criteria.query()).isEqualTo("catalog");
        assertThat(criteria.kind()).isEqualTo(RoleKind.CUSTOM);
        assertThat(criteria.active()).isTrue();
        assertThat(criteria.assignable()).isTrue();
        assertThat(criteria.authorityCode()).isEqualTo("CATALOG_READ");
    }
}
