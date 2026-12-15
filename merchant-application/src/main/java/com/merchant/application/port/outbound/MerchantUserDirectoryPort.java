package com.merchant.application.port.outbound;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

public interface MerchantUserDirectoryPort {
    Optional<UserDirectoryEntry> findByEmail(String email);

    Map<String, UserDirectoryEntry> findByUserIds(Set<String> userIds);

    record UserDirectoryEntry(
            String userId,
            String email
    ) {
    }
}
