package com.identity.domain.aggregate;

import com.grab.framework.domain.AggregateRoot;
import com.grab.framework.id.Id;
import com.identity.domain.enums.AccessAssignmentStatus;
import com.identity.domain.event.AccessAssignmentChangedEvent;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.valueobject.AccessScope;
import lombok.Getter;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

@Getter
public class AccessAssignment extends AggregateRoot<Id> {
    private static final Pattern ROLE_CODE_PATTERN = Pattern.compile("[A-Z][A-Z0-9_]*");

    private final Id userId;
    private final String roleCode;
    private final AccessScope scope;
    private AccessAssignmentStatus status;
    private final Id assignedBy;
    private final Instant createdAt;
    private Instant updatedAt;
    private final Instant expiresAt;

    public AccessAssignment(
            Id id,
            Id userId,
            String roleCode,
            AccessScope scope,
            AccessAssignmentStatus status,
            Id assignedBy,
            Instant createdAt,
            Instant updatedAt,
            Instant expiresAt
    ) {
        super(id);
        this.userId = Objects.requireNonNull(userId, "userId is required");
        this.roleCode = normalizeCode(roleCode, "role code");
        this.scope = Objects.requireNonNull(scope, "scope is required");
        this.status = Objects.requireNonNull(status, "status is required");
        this.assignedBy = assignedBy;
        this.createdAt = Objects.requireNonNull(createdAt, "createdAt is required");
        this.updatedAt = Objects.requireNonNull(updatedAt, "updatedAt is required");
        this.expiresAt = expiresAt;
    }

    public static AccessAssignment create(
            Id id,
            Id userId,
            String roleCode,
            AccessScope scope,
            Id assignedBy,
            Instant expiresAt
    ) {
        Instant now = Instant.now();
        return create(id, userId, roleCode, scope, assignedBy, expiresAt, now);
    }

    public static AccessAssignment create(
            Id id,
            Id userId,
            String roleCode,
            AccessScope scope,
            Id assignedBy,
            Instant expiresAt,
            Instant now
    ) {
        Id requiredUserId = Objects.requireNonNull(userId, "userId is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (Objects.equals(requiredUserId, assignedBy)) {
            throw selfAssignmentForbidden();
        }
        String normalizedRoleCode = normalizeCode(roleCode, "role code");
        if (expiresAt != null && !expiresAt.isAfter(requiredNow)) {
            throw invalidExpiration(expiresAt);
        }
        AccessAssignment assignment = new AccessAssignment(
                id,
                requiredUserId,
                normalizedRoleCode,
                scope,
                AccessAssignmentStatus.ACTIVE,
                assignedBy,
                requiredNow,
                requiredNow,
                expiresAt
        );
        assignment.addChangedEvent(null, requiredNow);
        return assignment;
    }

    public void suspend() {
        Instant now = Instant.now();
        suspend(now);
    }

    public void suspend(Instant now) {
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        transitionTo(AccessAssignmentStatus.SUSPENDED, AccessAssignmentStatus.ACTIVE, requiredNow);
    }

    public void changeStatus(AccessAssignmentStatus requestedStatus, Id requestedBy) {
        Instant now = Instant.now();
        changeStatus(requestedStatus, requestedBy, now);
    }

    public void changeStatus(AccessAssignmentStatus requestedStatus, Id requestedBy, Instant now) {
        AccessAssignmentStatus requiredStatus = Objects.requireNonNull(requestedStatus, "requestedStatus is required");
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (requiredStatus == AccessAssignmentStatus.SUSPENDED) {
            suspend(requiredNow);
        } else if (requiredStatus == AccessAssignmentStatus.ACTIVE) {
            reactivate(requestedBy, requiredNow);
        } else if (requiredStatus == AccessAssignmentStatus.REVOKED) {
            revoke(requiredNow);
        } else {
            throw invalidTransition(requiredStatus);
        }
    }

    public boolean expireIfDue(Instant instant) {
        Instant requiredInstant = Objects.requireNonNull(instant, "instant is required");
        if (isExpiredAt(requiredInstant)) {
            applyStatus(AccessAssignmentStatus.EXPIRED, requiredInstant);
            return true;
        }
        return false;
    }

    public void revoke() {
        Instant now = Instant.now();
        revoke(now);
    }

    public void revoke(Instant now) {
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (status == AccessAssignmentStatus.REVOKED) {
            return;
        }
        if (status == AccessAssignmentStatus.EXPIRED) {
            throw invalidTransition(AccessAssignmentStatus.REVOKED);
        }
        applyStatus(AccessAssignmentStatus.REVOKED, requiredNow);
    }

    public void retire(Instant now) {
        Instant requiredNow = Objects.requireNonNull(now, "now is required");
        if (!expireIfDue(requiredNow)) {
            revoke(requiredNow);
        }
    }

    public boolean hasRole(String candidateRoleCode) {
        if (candidateRoleCode == null || candidateRoleCode.isBlank()) {
            return false;
        }
        String trimmed = candidateRoleCode.trim();
        return roleCode.equalsIgnoreCase(trimmed);
    }

    public boolean isUsableBy(Id candidateUserId, Instant instant) {
        Instant requiredInstant = Objects.requireNonNull(instant, "instant is required");
        if (candidateUserId == null) {
            return false;
        }
        return userId.equals(candidateUserId) && isEffectiveAt(requiredInstant);
    }

    public boolean isEffectiveAt(Instant instant) {
        Instant requiredInstant = Objects.requireNonNull(instant, "instant is required");
        return status == AccessAssignmentStatus.ACTIVE
                && (expiresAt == null || expiresAt.isAfter(requiredInstant));
    }

    public AccessAssignmentStatus statusAt(Instant instant) {
        Instant requiredInstant = Objects.requireNonNull(instant, "instant is required");
        if (isExpiredAt(requiredInstant)) {
            return AccessAssignmentStatus.EXPIRED;
        }
        return status;
    }

    private void reactivate(Id requestedBy, Instant now) {
        Id requiredActor = Objects.requireNonNull(requestedBy, "requestedBy is required");
        if (userId.equals(requiredActor)) {
            throw selfAssignmentForbidden();
        }
        if (expireIfDue(now)) {
            return;
        }
        transitionTo(AccessAssignmentStatus.ACTIVE, AccessAssignmentStatus.SUSPENDED, now);
    }

    private boolean isExpiredAt(Instant instant) {
        boolean expirableStatus = status == AccessAssignmentStatus.ACTIVE
                || status == AccessAssignmentStatus.SUSPENDED;
        return expirableStatus && expiresAt != null && !expiresAt.isAfter(instant);
    }

    private void transitionTo(AccessAssignmentStatus requested, AccessAssignmentStatus required, Instant occurredAt) {
        if (status != required) {
            throw invalidTransition(requested);
        }
        applyStatus(requested, occurredAt);
    }

    private void applyStatus(AccessAssignmentStatus requested, Instant occurredAt) {
        AccessAssignmentStatus previous = status;
        status = requested;
        updatedAt = occurredAt;
        addChangedEvent(previous, occurredAt);
    }

    private void addChangedEvent(AccessAssignmentStatus previous, Instant occurredAt) {
        Id assignmentId = getId();
        String scopeKeyValue = scope.key().value();
        String scopeIdValue = scope.scopeId();
        AccessAssignmentChangedEvent event = new AccessAssignmentChangedEvent(
                assignmentId,
                userId,
                roleCode,
                scopeKeyValue,
                scopeIdValue,
                previous,
                status,
                occurredAt
        );
        addEvent(event);
    }

    private IdentityDomainValidationException invalidTransition(AccessAssignmentStatus requested) {
        IdentityDomainError error = new IdentityDomainError.InvalidAccessAssignmentStatusTransition(
                status.name(),
                requested.name()
        );
        return new IdentityDomainValidationException(
                error,
                "Access assignment cannot transition from " + status + " to " + requested
        );
    }

    private static IdentityDomainValidationException invalidExpiration(Instant expiresAt) {
        IdentityDomainError error = new IdentityDomainError.InvalidAccessExpiration(String.valueOf(expiresAt));
        return new IdentityDomainValidationException(error, "Access expiration must be in the future");
    }

    private static IdentityDomainValidationException selfAssignmentForbidden() {
        IdentityDomainError error = new IdentityDomainError.SelfAccessAssignmentForbidden();
        return new IdentityDomainValidationException(error, "Users cannot grant or reactivate their own access");
    }

    private static String normalizeCode(String value, String label) {
        if (value == null) {
            throw invalidCode(label, null);
        }
        String normalized = value.trim().toUpperCase(Locale.ROOT);
        if (!ROLE_CODE_PATTERN.matcher(normalized).matches()) {
            throw invalidCode(label, value);
        }
        return normalized;
    }

    private static IdentityDomainValidationException invalidCode(String label, String value) {
        IdentityDomainError error = new IdentityDomainError.InvalidAccessCode(label, String.valueOf(value));
        return new IdentityDomainValidationException(error, "Invalid " + label);
    }
}
