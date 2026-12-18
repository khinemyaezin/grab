package com.merchant.application.port.outbound;

import java.util.List;
import java.util.Set;

public interface IdentityRoleManagementPort {

    List<MerchantRoleEntry> listRoles(ListMerchantRolesRequest request);

    MerchantRoleEntry createRole(CreateMerchantRoleRequest request);

    MerchantRoleEntry updateRole(UpdateMerchantRoleRequest request);

    void removeRole(RemoveMerchantRoleRequest request);

    List<AssignableAuthorityEntry> listAssignableAuthorities(Set<String> allowedAuthorityCodes);

    record ListMerchantRolesRequest(
            String scopeKey,
            String scopeId,
            String query,
            String code,
            String kind,
            Boolean active,
            Boolean assignable,
            String authorityCode
    ) {
    }

    record CreateMerchantRoleRequest(
            String scopeKey,
            String scopeId,
            String roleCode,
            String name,
            String description,
            Set<String> authorityCodes
    ) {
        public CreateMerchantRoleRequest {
            authorityCodes = authorityCodes == null ? Set.of() : Set.copyOf(authorityCodes);
        }
    }

    record UpdateMerchantRoleRequest(
            String scopeKey,
            String scopeId,
            String roleCode,
            String name,
            String description,
            boolean active,
            Set<String> authorityCodes
    ) {
        public UpdateMerchantRoleRequest {
            authorityCodes = authorityCodes == null ? Set.of() : Set.copyOf(authorityCodes);
        }
    }

    record RemoveMerchantRoleRequest(
            String scopeKey,
            String scopeId,
            String roleCode
    ) {
    }

    record MerchantRoleEntry(
            String code,
            String name,
            String description,
            String kind,
            boolean active,
            boolean assignable,
            Set<String> authorities,
            String scopeKey,
            String scopeId
    ) {
        public MerchantRoleEntry {
            authorities = authorities == null ? Set.of() : Set.copyOf(authorities);
        }
    }

    record AssignableAuthorityEntry(
            String code,
            String moduleKey,
            String name,
            String description
    ) {
    }
}
