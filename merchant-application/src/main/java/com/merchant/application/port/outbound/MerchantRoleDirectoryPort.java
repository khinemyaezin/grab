package com.merchant.application.port.outbound;

import java.util.Optional;
import java.util.Set;

public interface MerchantRoleDirectoryPort {
    Optional<RoleDirectoryEntry> findAssignableRole(String roleCode);

    record RoleDirectoryEntry(
            String roleCode,
            Set<String> authorityCodes
    ) {
    }
}
