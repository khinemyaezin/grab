package com.identity.application.service;

import com.grab.framework.id.impl.CommonId;
import com.identity.application.model.write.RevokeSessionsByRoleCommand;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.port.outbound.AccessAssignmentRepository;
import com.identity.domain.port.outbound.SessionStore;
import com.identity.domain.valueobject.AccessScope;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RevokeSessionsByRoleServiceTest {

    @Test
    void execute_revokesOnlyAssignmentsHoldingTargetRoleInScope() {
        AccessAssignmentRepository assignments = mock(AccessAssignmentRepository.class);
        SessionStore sessions = mock(SessionStore.class);
        AccessScope scope = AccessScope.from("merchant.account", "mer-1");
        Instant now = Instant.parse("2026-12-21T00:00:00Z");
        AccessAssignment first = AccessAssignment.create(
                new CommonId("asn-1"),
                new CommonId("usr-1"),
                "CATALOG_MANAGER",
                scope,
                new CommonId("usr-owner"),
                null,
                now
        );
        AccessAssignment second = AccessAssignment.create(
                new CommonId("asn-2"),
                new CommonId("usr-2"),
                "CATALOG_MANAGER",
                scope,
                new CommonId("usr-owner"),
                null,
                now
        );
        when(assignments.findActiveByScopeAndRole(scope, "CATALOG_MANAGER")).thenReturn(List.of(first, second));

        RevokeSessionsByRoleService service = new RevokeSessionsByRoleService(assignments, sessions);
        service.execute(new RevokeSessionsByRoleCommand("merchant.account", "mer-1", "CATALOG_MANAGER"));

        verify(sessions).revokeByAssignment("asn-1");
        verify(sessions).revokeByAssignment("asn-2");
    }
}
