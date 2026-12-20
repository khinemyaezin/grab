package com.grab.service.sellerbff.port.outbound;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Outbound port for authenticated seller self-profile and access context switching.
 */
public interface SellerIdentityAdminOutboundPort {

    Optional<UserProfileDetailOutboundResult> findCurrentUser();

    List<AccessContextOutboundResult> listCurrentUserContexts();

    SellerAuthOutboundResult switchAccessContext(String userId, String targetAssignmentId, String currentRefreshToken);

    record UserProfileDetailOutboundResult(
            String id,
            String email,
            String status,
            String createdAt,
            List<AccessContextInfoOutboundResult> accessContexts
    ) {
        public record AccessContextInfoOutboundResult(
                String assignmentId,
                String roleCode,
                String scopeKey,
                String scopeId,
                String status
        ) {}
    }

    record AccessContextOutboundResult(
            String assignmentId,
            Set<String> roleCodes,
            String scopeKey,
            String scopeId,
            String expiresAt,
            String title,
            String subtitle
    ) {}

    record SellerAuthOutboundResult(
            String accessToken,
            String refreshToken,
            long expiresInMs,
            String userId,
            String email,
            Set<String> roles,
            String status,
            boolean contextSelectionRequired
    ) {}
}
