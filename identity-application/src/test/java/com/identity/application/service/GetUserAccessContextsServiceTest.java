package com.identity.application.service;

import com.grab.framework.id.impl.CommonId;
import com.identity.application.model.read.AccessAssignmentView;
import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.GetUserAccessContextsQuery;
import com.identity.application.model.read.RoleListView;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.application.model.read.RoleView;
import com.identity.application.model.read.ScopeCatalogView;
import com.identity.application.model.read.UserAccessContextsResult;
import com.identity.application.port.outbound.AccessAssignmentQueryPort;
import com.identity.application.port.outbound.RoleQueryPort;
import com.identity.application.port.outbound.ScopeCatalogQueryPort;
import com.identity.domain.enums.AccessAssignmentStatus;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class GetUserAccessContextsServiceTest {

    @Test
    void execute_resolvesContextsWithSingleBulkRoleLookupAndDisplayNames() {
        Map<String, String> parents = new LinkedHashMap<>();
        parents.put("merchant.account", null);
        parents.put("merchant.storefront", "merchant.account");
        ScopeCatalogView catalog = new ScopeCatalogView(
                parents,
                Map.of("merchant.account", "merchant", "merchant.storefront", "merchant"),
                Set.of()
        );
        ScopeCatalogQueryPort scopes = () -> catalog;

        AccessAssignmentView assignment1 = new AccessAssignmentView(
                "assign-1", "user-1", "MERCHANT_ADMIN", "merchant.account", "merchant-123",
                AccessAssignmentStatus.ACTIVE, AccessAssignmentStatus.ACTIVE, "admin",
                Instant.EPOCH, Instant.EPOCH, null, "Acme Merchant", "Primary Account"
        );
        AccessAssignmentView assignment2 = new AccessAssignmentView(
                "assign-2", "user-1", "STORE_MANAGER", "merchant.storefront", "store-456",
                AccessAssignmentStatus.ACTIVE, AccessAssignmentStatus.ACTIVE, "admin",
                Instant.EPOCH, Instant.EPOCH, null, "Acme Downtown Store", "Storefront"
        );

        AccessAssignmentQueryPort assignments = new AccessAssignmentQueryPort() {
            @Override
            public List<AccessAssignmentView> findByUser(String userId) {
                return List.of();
            }

            @Override
            public List<AccessAssignmentView> findEffectiveByUser(String userId, Instant queriedAt) {
                return List.of(assignment1, assignment2);
            }
        };

        AtomicInteger roleQueryCount = new AtomicInteger();
        RoleQueryPort roles = new RoleQueryPort() {
            @Override
            public List<RoleView> queryByName(String name) {
                return List.of();
            }

            @Override
            public Page<RoleListView> search(RoleSearchCriteria criteria, Pageable pageable) {
                return Page.empty();
            }

            @Override
            public List<RoleListView> findAllByScopeIsNullOrScope(String scopeKey, String scopeId) {
                return List.of();
            }

            @Override
            public Map<String, Set<String>> findActiveRoleAuthoritiesByCodes(Set<String> roleCodes) {
                roleQueryCount.incrementAndGet();
                assertThat(roleCodes).containsExactlyInAnyOrder("MERCHANT_ADMIN", "STORE_MANAGER");
                return Map.of(
                        "MERCHANT_ADMIN", Set.of("ORDER_READ", "ORDER_WRITE"),
                        "STORE_MANAGER", Set.of("CATALOG_READ")
                );
            }

            @Override
            public List<AssignableAuthorityView> findActiveAuthoritiesByCodes(Set<String> authorityCodes) {
                return List.of();
            }

            @Override
            public List<AssignableAuthorityView> findAllActiveAuthorities() {
                return List.of();
            }
        };

        GetUserAccessContextsService service = new GetUserAccessContextsService(scopes, assignments, roles);
        UserAccessContextsResult result = service.execute(new GetUserAccessContextsQuery(new CommonId("user-1")));

        assertThat(roleQueryCount.get()).isEqualTo(1);
        assertThat(result.userId()).isEqualTo(new CommonId("user-1"));
        assertThat(result.contexts()).hasSize(2);

        UserAccessContextsResult.AccessContextView ctx1 = result.contexts().stream()
                .filter(c -> c.scopeKey().equals("merchant.account"))
                .findFirst()
                .orElseThrow();
        assertThat(ctx1.assignmentId()).isEqualTo("assign-1");
        assertThat(ctx1.scopeId()).isEqualTo("merchant-123");
        assertThat(ctx1.role()).isEqualTo("MERCHANT_ADMIN");
        assertThat(ctx1.displayName()).isEqualTo("Acme Merchant");
        assertThat(ctx1.authorities()).containsExactlyInAnyOrder("ORDER_READ", "ORDER_WRITE");

        UserAccessContextsResult.AccessContextView ctx2 = result.contexts().stream()
                .filter(c -> c.scopeKey().equals("merchant.storefront"))
                .findFirst()
                .orElseThrow();
        assertThat(ctx2.assignmentId()).isEqualTo("assign-2");
        assertThat(ctx2.scopeId()).isEqualTo("store-456");
        assertThat(ctx2.displayName()).isEqualTo("Acme Downtown Store");
        assertThat(ctx2.authorities()).containsExactly("CATALOG_READ");
    }
}
