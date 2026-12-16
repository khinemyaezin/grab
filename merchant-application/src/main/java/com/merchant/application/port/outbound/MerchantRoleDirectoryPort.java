package com.merchant.application.port.outbound;

import java.util.Optional;

public interface MerchantRoleDirectoryPort {
    Optional<RoleDirectoryEntry> findAssignableRole(String roleCode);

    record RoleDirectoryEntry(
            String roleCode
    ) {
    }
}
