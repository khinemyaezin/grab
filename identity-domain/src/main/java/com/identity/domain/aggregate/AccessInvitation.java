package com.identity.domain.aggregate;

import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.id.Id;
import com.identity.domain.enums.InvitationStatus;
import com.identity.domain.event.AccessInvitationChangedEvent;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.valueobject.AccessScope;
import com.identity.domain.valueobject.Email;
import lombok.Getter;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

@Getter
public class AccessInvitation extends AggregateRoot<Id> {
    private static final Pattern ROLE_CODE_PATTERN = Pattern.compile("[A-Z][A-Z0-9_]*");
    private static final Pattern TOKEN_HASH_PATTERN = Pattern.compile("[a-fA-F0-9]{64}");

    private final Email inviteeEmail;
    private final String roleCode;
    private final AccessScope scope;
    private String tokenHash;
    private final Id invitedBy;
    private InvitationStatus status;
    private final Instant createdAt;
    private Instant expiresAt;
    private Id acceptedBy;
    private Instant updatedAt;

    public AccessInvitation(
            Id id,
            Email inviteeEmail,
            String roleCode,
            AccessScope scope,
            String tokenHash,
            Id invitedBy,
            InvitationStatus status,
            Instant createdAt,
            Instant expiresAt,
            Id acceptedBy,
            Instant updatedAt
    ) {
        super(id);
        this.inviteeEmail = Objects.requireNonNull(inviteeEmail, "inviteeEmail is required");
        this.roleCode = normalizeCode(roleCode);
        this.scope = Objects.requireNonNull(scope, "scope is required");
        this.tokenHash = validateTokenHash(tokenHash);
        this.invitedBy = Objects.requireNonNull(invitedBy, "invitedBy is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.expiresAt = Objects.requireNonNull(expiresAt, "expiresAt is required");
        this.acceptedBy = acceptedBy;
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
    }

    public static AccessInvitation create(
            Id id,
            Email inviteeEmail,
            String roleCode,
            AccessScope scope,
            String tokenHash,
            Id invitedBy,
            Email inviterEmail,
            Instant expiresAt
    ) {
        Instant now = Instant.now();
        return create(id, inviteeEmail, roleCode, scope, tokenHash, invitedBy, inviterEmail, expiresAt, now);
    }

    public static AccessInvitation create(
            Id id,
            Email inviteeEmail,
            String roleCode,
            AccessScope scope,
            String tokenHash,
            Id invitedBy,
            Email inviterEmail,
            Instant expiresAt,
            Instant now
    ) {
        Email requiredInviterEmail = Objects.requireNonNull(inviterEmail, "inviterEmail is required");
        Email requiredInviteeEmail = Objects.requireNonNull(inviteeEmail, "inviteeEmail is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (requiredInviteeEmail.equals(requiredInviterEmail)) {
            IdentityDomainError error = new IdentityDomainError.SelfAccessInvitationForbidden();
            throw new IdentityDomainValidationException(error, "Users cannot invite themselves");
        }
        String normalizedRoleCode = normalizeCode(roleCode);
        if (expiresAt == null || !expiresAt.isAfter(requiredNow)) {
            throw invalidExpiration(expiresAt);
        }
        AccessInvitation invitation = new AccessInvitation(
                id,
                requiredInviteeEmail,
                normalizedRoleCode,
                scope,
                tokenHash,
                invitedBy,
                InvitationStatus.PENDING,
                requiredNow,
                expiresAt,
                null,
                requiredNow
        );
        invitation.addChangedEvent(null, requiredNow);
        return invitation;
    }

    public void accept(Id userId, Email acceptorEmail, Instant now) {
        Id requiredUserId = Objects.requireNonNull(userId, "userId is required");
        Email requiredAcceptorEmail = Objects.requireNonNull(acceptorEmail, "acceptorEmail is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (!inviteeEmail.equals(requiredAcceptorEmail)) {
            IdentityDomainError error = new IdentityDomainError.AccessInvitationRecipientMismatch();
            throw new IdentityDomainValidationException(
                    error,
                    "Only the intended recipient can accept the invitation"
            );
        }
        ensurePending(requiredNow);
        InvitationStatus previous = status;
        status = InvitationStatus.ACCEPTED;
        acceptedBy = requiredUserId;
        updatedAt = requiredNow;
        addChangedEvent(previous, requiredNow);
    }

    public void decline(Id userId, Email declinerEmail, Instant now) {
        Objects.requireNonNull(userId, "userId is required");
        Email requiredDeclinerEmail = Objects.requireNonNull(declinerEmail, "declinerEmail is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (!inviteeEmail.equals(requiredDeclinerEmail)) {
            IdentityDomainError error = new IdentityDomainError.AccessInvitationRecipientMismatch();
            throw new IdentityDomainValidationException(
                    error,
                    "Only the intended recipient can decline the invitation"
            );
        }
        ensurePendingFor(InvitationStatus.DECLINED, requiredNow);
        InvitationStatus previous = status;
        status = InvitationStatus.DECLINED;
        updatedAt = requiredNow;
        addChangedEvent(previous, requiredNow);
    }

    public void resend(String newTokenHash, Instant newExpiresAt, Instant now) {
        String validatedTokenHash = validateTokenHash(newTokenHash);
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (status != InvitationStatus.PENDING) {
            throw invalidTransition(InvitationStatus.PENDING);
        }
        if (newExpiresAt == null || !newExpiresAt.isAfter(requiredNow)) {
            throw invalidExpiration(newExpiresAt);
        }
        tokenHash = validatedTokenHash;
        expiresAt = newExpiresAt;
        updatedAt = requiredNow;
        addChangedEvent(InvitationStatus.PENDING, requiredNow);
    }

    public void cancel() {
        Instant now = Instant.now();
        cancel(now);
    }

    public void cancel(Instant now) {
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (status != InvitationStatus.PENDING) {
            throw invalidTransition(InvitationStatus.CANCELLED);
        }
        InvitationStatus previous = status;
        status = InvitationStatus.CANCELLED;
        updatedAt = requiredNow;
        addChangedEvent(previous, requiredNow);
    }

    public boolean isPendingAt(Instant now) {
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        return status == InvitationStatus.PENDING && expiresAt.isAfter(requiredNow);
    }

    public boolean matchesScope(AccessScope expectedScope) {
        if (expectedScope == null) {
            return true;
        }
        return scope.equals(expectedScope);
    }

    private void ensurePending(Instant now) {
        ensurePendingFor(InvitationStatus.ACCEPTED, now);
    }

    private void ensurePendingFor(InvitationStatus requested, Instant now) {
        if (status != InvitationStatus.PENDING) {
            throw invalidTransition(requested);
        }
        if (!expiresAt.isAfter(now)) {
            InvitationStatus previous = status;
            status = InvitationStatus.EXPIRED;
            updatedAt = now;
            addChangedEvent(previous, now);
            IdentityDomainError error = new IdentityDomainError.AccessInvitationExpired();
            throw new IdentityDomainValidationException(error, "Access invitation has expired");
        }
    }

    private void addChangedEvent(InvitationStatus previous, Instant occurredAt) {
        Id invitationId = getId();
        String inviteeEmailValue = inviteeEmail.value();
        String scopeKeyValue = scope.key().value();
        String scopeIdValue = scope.scopeId();
        AccessInvitationChangedEvent event = new AccessInvitationChangedEvent(
                invitationId,
                inviteeEmailValue,
                roleCode,
                scopeKeyValue,
                scopeIdValue,
                invitedBy,
                acceptedBy,
                previous,
                status,
                occurredAt
        );
        addEvent(event);
    }

    private IdentityDomainValidationException invalidTransition(InvitationStatus requested) {
        IdentityDomainError error = new IdentityDomainError.InvalidAccessInvitationStatusTransition(
                status.name(),
                requested.name()
        );
        return new IdentityDomainValidationException(
                error,
                "Access invitation cannot transition from " + status + " to " + requested
        );
    }

    private static String normalizeCode(String value) {
        if (value == null) {
            throw invalidCode(null);
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ROLE_CODE_PATTERN.matcher(normalized).matches()) {
            throw invalidCode(value);
        }
        return normalized;
    }

    private static String validateTokenHash(String value) {
        if (value == null || !TOKEN_HASH_PATTERN.matcher(value).matches()) {
            IdentityDomainError error = new IdentityDomainError.InvalidInvitationTokenHash();
            throw new IdentityDomainValidationException(error, "Invitation token hash is invalid");
        }
        return value.toLowerCase(Locale.ROOT);
    }

    private static IdentityDomainValidationException invalidCode(String value) {
        IdentityDomainError error = new IdentityDomainError.InvalidAccessCode(
                "invitation role code",
                String.valueOf(value)
        );
        return new IdentityDomainValidationException(error, "Invalid invitation role code");
    }

    private static IdentityDomainValidationException invalidExpiration(Instant expiresAt) {
        IdentityDomainError error = new IdentityDomainError.InvalidAccessExpiration(String.valueOf(expiresAt));
        return new IdentityDomainValidationException(error, "Invitation expiration must be in the future");
    }
}
