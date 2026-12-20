package com.identity.application.service;

import com.identity.application.model.read.AccessAssignmentView;
import com.identity.application.model.read.GetUserAccessContextsQuery;
import com.identity.application.model.read.ScopeCatalogView;
import com.identity.application.model.read.UserAccessContextsResult;
import com.identity.application.model.read.UserAccessContextsResult.AccessContextView;
import com.identity.application.port.inbound.GetUserAccessContextsUseCase;
import com.identity.application.port.outbound.AccessAssignmentQueryPort;
import com.identity.application.port.outbound.RoleQueryPort;
import com.identity.application.port.outbound.ScopeCatalogQueryPort;
import com.identity.domain.valueobject.ScopeHierarchy;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

@RequiredArgsConstructor
public class GetUserAccessContextsService implements GetUserAccessContextsUseCase {
    private final ScopeCatalogQueryPort scopes;
    private final AccessAssignmentQueryPort assignments;
    private final RoleQueryPort roles;

    @Override
    public UserAccessContextsResult execute(GetUserAccessContextsQuery query) {
        if (query.userId() == null) {
            return new UserAccessContextsResult(null, List.of());
        }
        ScopeCatalogView catalog = scopes.load();
        ScopeHierarchy hierarchy = catalog.hierarchy();
        Instant now = Instant.now();
        String userIdValue = query.userId().getValue();
        List<AccessAssignmentView> views = assignments.findEffectiveByUser(userIdValue, now);

        Map<ContextKey, List<AccessAssignmentView>> grouped = views.stream()
                .filter(assignment -> hierarchy.isEffective(assignment.scopeKey()))
                .collect(Collectors.groupingBy(
                        a -> new ContextKey(a.scopeKey(), a.scopeId()),
                        LinkedHashMap::new,
                        Collectors.toList()
                ));

        Set<String> allRoleCodes = grouped.values().stream()
                .flatMap(List::stream)
                .map(AccessAssignmentView::roleCode)
                .collect(Collectors.toSet());
        Map<String, Set<String>> authoritiesByRole = roles.findActiveRoleAuthoritiesByCodes(allRoleCodes);

        List<AccessContextView> contextViews = new ArrayList<>();
        for (List<AccessAssignmentView> contextAssignments : grouped.values()) {
            AccessAssignmentView anchor = contextAssignments.getFirst();
            Set<String> authorities = new TreeSet<>();
            for (AccessAssignmentView assignment : contextAssignments) {
                String roleCode = assignment.roleCode();
                Set<String> roleAuthorities = authoritiesByRole.getOrDefault(roleCode, Set.of());
                authorities.addAll(roleAuthorities);
            }

            String title = anchor.title();
            String displayName = title != null && !title.isBlank()
                    ? title
                    : anchor.scopeKey() + ":" + anchor.scopeId();

            contextViews.add(new AccessContextView(
                    anchor.id(),
                    anchor.scopeKey(),
                    anchor.scopeId(),
                    anchor.roleCode(),
                    displayName,
                    authorities
            ));
        }

        return new UserAccessContextsResult(query.userId(), contextViews);
    }

    private record ContextKey(String scopeKey, String scopeId) {}
}
