package com.merchant.application.port.outbound;

import java.util.List;
import java.util.Set;

public interface IdentityRoleManagementPort {

    MerchantRolePage listRoles(ListMerchantRolesRequest request);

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
            String authorityCode,
            Set<String> allowedUnscopedSystemRoleCodes,
            int page,
            int size
    ) {
        public ListMerchantRolesRequest {
            allowedUnscopedSystemRoleCodes = allowedUnscopedSystemRoleCodes == null
                    ? Set.of()
                    : Set.copyOf(allowedUnscopedSystemRoleCodes);
        }
    }

    record MerchantRolePage(
            List<MerchantRoleEntry> content,
            long totalElements
    ) {
        public MerchantRolePage {
            content = content == null ? List.of() : List.copyOf(content);
        }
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
