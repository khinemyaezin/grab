package com.identity.domain.service;

import com.grab.framework.id.Id;
import com.identity.domain.aggregate.AccessAssignment;
import com.identity.domain.aggregate.Role;
import com.identity.domain.valueobject.AccessScope;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

public final class AccessReplacementDomainService {

    public AccessReplacementOutcome planReplacement(
            List<AccessAssignment> currentAssignments,
            Id userId,
            AccessScope scope,
            String previousRoleCode,
            Optional<Role> replacementRole,
            Id newAssignmentId,
            Instant now
    ) {
        return planReplacement(
                currentAssignments, userId, scope, previousRoleCode, replacementRole, () -> newAssignmentId, now
        );
    }

    public AccessReplacementOutcome planReplacement(
            List<AccessAssignment> currentAssignments,
            Id userId,
            AccessScope scope,
            String previousRoleCode,
            Optional<Role> replacementRole,
            Supplier<Id> newAssignmentIdSupplier,
            Instant now
    ) {
        Objects.requireNonNull(userId, "userId is required");
        Objects.requireNonNull(scope, "scope is required");
        Objects.requireNonNull(now, "now is required");
        List<AccessAssignment> safeCurrent = currentAssignments == null ? List.of() : currentAssignments;
        String normalizedPrevious = normalizeBlankToNull(previousRoleCode);

        AccessAssignment existingReplacement = null;
        if (replacementRole.isPresent()) {
            Role role = replacementRole.get();
            role.requireAssignableTo(scope);
            String targetCode = role.getCode();
            for (AccessAssignment current : safeCurrent) {
                if (current.hasRole(targetCode) && current.isEffectiveAt(now)) {
                    existingReplacement = current;
                    break;
                }
            }
        }

        List<AccessAssignment> retired = new ArrayList<>();
        for (AccessAssignment current : safeCurrent) {
            if (existingReplacement != null && current.getId().equals(existingReplacement.getId())) {
                continue;
            }
            boolean shouldRetire = normalizedPrevious == null
                    || current.hasRole(normalizedPrevious);
            if (shouldRetire) {
                current.retire(now);
                retired.add(current);
            }
        }

        if (existingReplacement != null) {
            return new AccessReplacementOutcome(List.copyOf(retired), existingReplacement, false);
        }
        if (replacementRole.isEmpty()) {
            return new AccessReplacementOutcome(List.copyOf(retired), null, false);
        }
        Role role = replacementRole.get();
        Id newAssignmentId = Objects.requireNonNull(newAssignmentIdSupplier, "newAssignmentIdSupplier is required").get();
        AccessAssignment created = AccessAssignment.create(
                newAssignmentId,
                userId,
                role.getCode(),
                scope,
                null,
                null,
                now
        );
        return new AccessReplacementOutcome(List.copyOf(retired), created, true);
    }

    private static String normalizeBlankToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    public record AccessReplacementOutcome(
            List<AccessAssignment> retiredAssignments,
            AccessAssignment activeAssignment,
            boolean createdNewAssignment
    ) {
        public Optional<AccessAssignment> lastRetired() {
            if (retiredAssignments.isEmpty()) {
                return Optional.empty();
            }
            return Optional.of(retiredAssignments.getLast());
        }
    }
}
