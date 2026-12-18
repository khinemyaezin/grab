package com.grab.service.sellerbff.port.outbound;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Outbound port for User Admin, Role Governance, and Access Assignments in Seller Platform BFF.
 */
public interface SellerIdentityAdminOutboundPort {

    Optional<UserProfileDetailOutboundResult> findCurrentUser();

    RoleOutboundResult createRole(CreateRoleRecord request);

    void grantAuthorityToRole(String roleCode, String authorityCode);

    void revokeAuthorityFromRole(String roleCode, String authorityCode);

    RolePageOutboundResult listRoles(String name, int page, int size);

    List<RoleSearchOutboundResult> searchRoles(String name);

    List<AuthorityOptionOutboundResult> listAssignableMerchantAuthorities();

    AccessAssignmentOutboundResult grantAccess(
            GrantAccessRecord request,
            String actorUserId,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoles
    );

    AccessAssignmentOutboundResult changeAssignmentStatus(
            String assignmentId,
            String status,
            String actorUserId,
            String actorScopeKey,
            String actorScopeId,
            Set<String> actorRoles
    );

    List<AccessAssignmentOutboundResult> listAssignmentsForUser(String userId, String actorScopeKey, String actorScopeId);

    List<AccessContextOutboundResult> listCurrentUserContexts();

    SellerAuthOutboundResult switchAccessContext(String userId, String targetAssignmentId, String currentRefreshToken);

    record CreateRoleRecord(
            String code,
            String name,
            String description,
            Set<String> authorityCodes
    ) {}

    record GrantAccessRecord(
            String userId,
            String roleCode,
            String scopeKey,
            String scopeId,
            Instant expiresAt
    ) {}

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

    record RoleOutboundResult(
            String code,
            String name,
            String description,
            String kind,
            boolean active,
            boolean assignable,
            Set<String> authorities
    ) {}

    record RolePageOutboundResult(
            List<RoleOutboundResult> content,
            int page,
            int size,
            long totalElements
    ) {}

    record RoleSearchOutboundResult(
            Long id,
            String name,
            String code
    ) {}

    record AuthorityOptionOutboundResult(
            String code,
            String moduleKey,
            String name,
            String description
    ) {}

    record AccessAssignmentOutboundResult(
            String id,
            String userId,
            String roleCode,
            String scopeKey,
            String scopeId,
            String status,
            String assignedBy,
            String createdAt,
            String updatedAt,
            String expiresAt
    ) {}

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
