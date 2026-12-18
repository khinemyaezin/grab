package com.identity.application.service;

import com.identity.application.model.read.ListRolesQuery;
import com.identity.application.model.read.ListRolesResult;
import com.identity.application.model.read.RoleListView;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.application.port.outbound.RoleQueryPort;
import com.identity.domain.enums.RoleKind;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;

import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ListRolesServiceTest {

    @Test
    void delegatesCriteriaAndPageableToRoleQueryPortSearch() {
        RoleQueryPort port = mock(RoleQueryPort.class);
        PageRequest pageable = PageRequest.of(0, 10);
        RoleSearchCriteria criteria = new RoleSearchCriteria(
                "catalog",
                null,
                RoleKind.CUSTOM,
                true,
                true,
                "CATALOG_READ",
                null,
                false
        );
        RoleListView view = new RoleListView(
                "CATALOG_EDITOR", "Catalog Editor", "Desc", "CUSTOM", true, true, Set.of("CATALOG_READ"), null, null
        );
        when(port.search(criteria, pageable)).thenReturn(new PageImpl<>(List.of(view), pageable, 1));

        ListRolesService service = new ListRolesService(port);
        Page<ListRolesResult> result = service.execute(new ListRolesQuery(criteria, pageable));

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.getContent()).extracting(ListRolesResult::code).containsExactly("CATALOG_EDITOR");
        verify(port).search(criteria, pageable);
    }

    @Test
    void normalizesNullCriteriaToEmptyCriteria() {
        RoleQueryPort port = mock(RoleQueryPort.class);
        PageRequest pageable = PageRequest.of(0, 10);
        when(port.search(RoleSearchCriteria.empty(), pageable)).thenReturn(Page.empty(pageable));

        ListRolesService service = new ListRolesService(port);
        service.execute(new ListRolesQuery((RoleSearchCriteria) null, pageable));

        verify(port).search(RoleSearchCriteria.empty(), pageable);
    }
}
