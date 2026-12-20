package com.identity.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.ExternalUserProvisionResult;
import com.identity.application.model.write.UpdateExternalUserStatusCommand;
import com.identity.application.port.inbound.UpdateExternalUserUseCase;
import com.identity.domain.aggregate.User;
import com.identity.domain.enums.UserStatus;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.port.outbound.ExternalIdentityRepository;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.valueobject.Email;
import com.identity.domain.valueobject.ExternalIdentity;

import java.util.Objects;
import java.util.Optional;

public class UpdateExternalUserService implements UpdateExternalUserUseCase {
    private static final String DEFAULT_ISSUER = "authorization-server";

    private final UserRepository users;
    private final ExternalIdentityRepository externalIdentities;
    private final IdGenerator idGenerator;
    private final String issuer;

    public UpdateExternalUserService(
            UserRepository users,
            ExternalIdentityRepository externalIdentities,
            IdGenerator idGenerator
    ) {
        this(users, externalIdentities, idGenerator, DEFAULT_ISSUER);
    }

    public UpdateExternalUserService(
            UserRepository users,
            ExternalIdentityRepository externalIdentities,
            IdGenerator idGenerator,
            String issuer
    ) {
        this.users = Objects.requireNonNull(users, "users is required");
        this.externalIdentities = Objects.requireNonNull(externalIdentities, "externalIdentities is required");
        this.idGenerator = Objects.requireNonNull(idGenerator, "idGenerator is required");
        this.issuer = Objects.requireNonNull(issuer, "issuer is required");
    }

    @Override
    public ExternalUserProvisionResult execute(UpdateExternalUserStatusCommand command) {
        String rawIdentifier = command.idOrExternalId();
        if (rawIdentifier == null || rawIdentifier.isBlank()) {
            IdentityServiceError error = new IdentityServiceError.UserNotFound("");
            throw new IdentityServiceException(error, "User identifier is required");
        }
        String identifier = rawIdentifier.trim();
        ResolvedUser resolved = findUser(identifier)
                .orElseThrow(() -> userNotFound(identifier));

        User user = resolved.user();
        boolean changed = applyRequestedStatus(user, command.active());
        if (changed) {
            users.save(user);
        }

        return new ExternalUserProvisionResult(
                user.getId(),
                resolved.externalId(),
                user.getEmail().value(),
                null,
                null,
                user.getStatus().name(),
                false
        );
    }

    private Optional<ResolvedUser> findUser(String identifier) {
        Optional<ExternalIdentity> linked = externalIdentities.findByIssuerAndSubject(issuer, identifier);
        if (linked.isPresent()) {
            Id userId = linked.get().userId();
            return users.findById(userId).map(user -> new ResolvedUser(user, identifier));
        }

        Optional<User> byId = findByPlatformId(identifier);
        if (byId.isPresent()) {
            User user = byId.get();
            String extId = externalIdentities.findByUserId(user.getId())
                    .map(ExternalIdentity::subject)
                    .orElse(null);
            return Optional.of(new ResolvedUser(user, extId));
        }

        Optional<User> byEmail = findByEmail(identifier);
        if (byEmail.isPresent()) {
            User user = byEmail.get();
            String extId = externalIdentities.findByUserId(user.getId())
                    .map(ExternalIdentity::subject)
                    .orElse(null);
            return Optional.of(new ResolvedUser(user, extId));
        }

        return Optional.empty();
    }

    private Optional<User> findByPlatformId(String identifier) {
        try {
            Id userId = idGenerator.convertIdFrom(identifier);
            return users.findById(userId);
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private Optional<User> findByEmail(String identifier) {
        try {
            Email email = new Email(identifier);
            return users.findByEmail(email);
        } catch (IdentityDomainValidationException exception) {
            return Optional.empty();
        }
    }

    private static boolean applyRequestedStatus(User user, boolean active) {
        if (active) {
            if (user.getStatus() == UserStatus.SUSPENDED) {
                user.reactivate();
                return true;
            }
            return false;
        }
        if (user.getStatus() != UserStatus.SUSPENDED) {
            user.suspend();
            return true;
        }
        return false;
    }

    private static IdentityServiceException userNotFound(String identifier) {
        IdentityServiceError error = new IdentityServiceError.UserNotFound(identifier);
        return new IdentityServiceException(error, "User not found");
    }

    private record ResolvedUser(User user, String externalId) {
    }
}
