package com.identity.domain.service;

import com.grab.framework.id.Id;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.AccessInvitation;
import com.identity.domain.aggregate.Role;
import com.identity.domain.aggregate.SecurityCatalog;
import com.identity.domain.aggregate.User;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import com.identity.domain.valueobject.ScopeHierarchy;

import java.time.Instant;
import java.util.Objects;

public final class AccessInvitationDomainService {

    public AccessInvitation createInvitation(
            Id invitationId,
            Email inviteeEmail,
            Role role,
            AccessScope targetScope,
            User inviter,
            AccessScope actorScope,
            ScopeHierarchy hierarchy,
            String tokenHash,
            Instant expiresAt
    ) {
        Instant now = Instant.now();
        return createInvitation(
                invitationId,
                inviteeEmail,
                role,
                targetScope,
                inviter,
                actorScope,
                hierarchy,
                tokenHash,
                expiresAt,
                now
        );
    }

    public AccessInvitation createInvitation(
            Id invitationId,
            Email inviteeEmail,
            Role role,
            AccessScope targetScope,
            User inviter,
            AccessScope actorScope,
            ScopeHierarchy hierarchy,
            String tokenHash,
            Instant expiresAt,
            Instant now
    ) {
        Objects.requireNonNull(role, "role is required");
        Objects.requireNonNull(inviter, "inviter is required");
        Objects.requireNonNull(actorScope, "actorScope is required");
        Objects.requireNonNull(targetScope, "targetScope is required");
        Objects.requireNonNull(hierarchy, "hierarchy is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        role.requireAssignableTo(targetScope);
        actorScope.requireEncompasses(targetScope, hierarchy);
        return AccessInvitation.create(
                invitationId,
                inviteeEmail,
                role.getCode(),
                targetScope,
                tokenHash,
                inviter.getId(),
                inviter.getEmail(),
                expiresAt,
                requiredNow
        );
    }

    public AccessAssignment acceptInvitation(
            AccessInvitation invitation,
            Id assignmentId,
            User acceptor,
            Email acceptorEmail,
            Role role,
            SecurityCatalog catalog,
            Instant now
    ) {
        Objects.requireNonNull(invitation, "invitation is required");
        Objects.requireNonNull(acceptor, "acceptor is required");
        Objects.requireNonNull(role, "role is required");
        Objects.requireNonNull(catalog, "catalog is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        AccessScope invitationScope = invitation.getScope();
        String scopeKeyValue = invitationScope.key().value();
        catalog.requireEffectiveScope(scopeKeyValue);
        role.requireAssignableTo(invitationScope);
        Email effectiveEmail = acceptorEmail != null ? acceptorEmail : acceptor.getEmail();
        invitation.accept(acceptor.getId(), effectiveEmail, requiredNow);
        return AccessAssignment.create(
                assignmentId,
                acceptor.getId(),
                invitation.getRoleCode(),
                invitationScope,
                invitation.getInvitedBy(),
                null,
                requiredNow
        );
    }

    public void cancelInvitation(
            AccessInvitation invitation,
            AccessScope actorScope,
            ScopeHierarchy hierarchy
    ) {
        Instant now = Instant.now();
        cancelInvitation(invitation, actorScope, hierarchy, now);
    }

    public void cancelInvitation(
            AccessInvitation invitation,
            AccessScope actorScope,
            ScopeHierarchy hierarchy,
            Instant now
    ) {
        Objects.requireNonNull(invitation, "invitation is required");
        Objects.requireNonNull(actorScope, "actorScope is required");
        Objects.requireNonNull(hierarchy, "hierarchy is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        AccessScope invitationScope = invitation.getScope();
        actorScope.requireEncompasses(invitationScope, hierarchy);
        invitation.cancel(requiredNow);
    }

    public void declineInvitation(
            AccessInvitation invitation,
            User decliner,
            Email declinerEmail,
            Instant now
    ) {
        Objects.requireNonNull(invitation, "invitation is required");
        Objects.requireNonNull(decliner, "decliner is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        Email effectiveEmail = declinerEmail != null ? declinerEmail : decliner.getEmail();
        Id declinerId = decliner.getId();
        invitation.decline(declinerId, effectiveEmail, requiredNow);
    }

    public void resendInvitation(
            AccessInvitation invitation,
            AccessScope actorScope,
            ScopeHierarchy hierarchy,
            String newTokenHash,
            Instant newExpiresAt,
            Instant now
    ) {
        Objects.requireNonNull(invitation, "invitation is required");
        Objects.requireNonNull(actorScope, "actorScope is required");
        Objects.requireNonNull(hierarchy, "hierarchy is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        AccessScope invitationScope = invitation.getScope();
        actorScope.requireEncompasses(invitationScope, hierarchy);
        invitation.resend(newTokenHash, newExpiresAt, requiredNow);
    }
}
