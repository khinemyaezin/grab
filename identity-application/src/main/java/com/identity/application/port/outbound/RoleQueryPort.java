package com.identity.application.port.outbound;

import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.RoleListView;
import com.identity.application.model.read.RoleSearchCriteria;
import com.identity.application.model.read.RoleView;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface RoleQueryPort {
    List<RoleView> queryByName(String name);

    Page<RoleListView> search(RoleSearchCriteria criteria, Pageable pageable);

    List<RoleListView> findAllByScopeIsNullOrScope(String scopeKey, String scopeId);

    Map<String, Set<String>> findActiveRoleAuthoritiesByCodes(Set<String> roleCodes);

    List<AssignableAuthorityView> findActiveAuthoritiesByCodes(Set<String> authorityCodes);

    List<AssignableAuthorityView> findAllActiveAuthorities();
}
