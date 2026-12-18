package com.merchant.application.port.outbound;

import java.util.List;

public interface MerchantRoleDirectoryPort {
    List<RoleDirectoryEntry> findRolesByScope(String scopeKey, String scopeId);

    record RoleDirectoryEntry(
            String roleCode,
            String kind,
            boolean active,
            boolean assignable,
            String scopeKey,
            String scopeId
    ) {
    }
}
