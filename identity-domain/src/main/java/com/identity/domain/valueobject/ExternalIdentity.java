package com.identity.domain.valueobject;

import com.grab.framework.id.Id;
import com.identity.domain.exception.IdentityDomainError;
import com.identity.domain.exception.IdentityDomainValidationException;

import java.time.LocalDateTime;
import java.util.Objects;

public record ExternalIdentity(
        Id userId,
        String issuer,
        String subject,
        String directoryId,
        String resourceId,
        String linkedBy,
        String updatedBy,
        boolean enabled,
        long directoryRevision,
        LocalDateTime linkedAt,
        LocalDateTime directoryObservedAt
) {
    public ExternalIdentity {
        Objects.requireNonNull(userId, "userId is required");
        requireText("issuer", issuer);
        requireText("subject", subject);
        if ((directoryId == null) != (resourceId == null)) {
            IdentityDomainError error = new IdentityDomainError.InvalidExternalIdentity("directoryId,resourceId");
            throw new IdentityDomainValidationException(error, "directoryId and resourceId must be provided together");
        }
        if (directoryId != null) {
            requireText("directoryId", directoryId);
            requireText("resourceId", resourceId);
        }
        if (directoryRevision < 0) {
            IdentityDomainError error = new IdentityDomainError.InvalidExternalIdentity("directoryRevision");
            throw new IdentityDomainValidationException(error, "directoryRevision must not be negative");
        }
        Objects.requireNonNull(linkedAt, "linkedAt is required");
    }

    public static ExternalIdentity link(
            Id userId,
            String issuer,
            String subject,
            String directoryId,
            String resourceId,
            String linkedBy,
            LocalDateTime linkedAt
    ) {
        return new ExternalIdentity(
                userId,
                issuer,
                subject,
                directoryId,
                resourceId,
                linkedBy,
                linkedBy,
                true,
                0,
                linkedAt,
                null
        );
    }

    private static void requireText(String name, String value) {
        if (value == null || value.isBlank() || !value.equals(value.strip())) {
            IdentityDomainError error = new IdentityDomainError.InvalidExternalIdentity(name);
            throw new IdentityDomainValidationException(error, name + " is required and must be trimmed");
        }
    }
}
