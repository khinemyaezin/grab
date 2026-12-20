package com.identity.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.identity.application.exception.IdentityServiceError;
import com.identity.application.exception.IdentityServiceException;
import com.identity.application.model.write.ExternalUserProvisionResult;
import com.identity.application.model.write.ProvisionExternalUserCommand;
import com.identity.application.port.inbound.ProvisionExternalUserUseCase;
import com.identity.domain.aggregate.User;
import com.identity.domain.port.outbound.ExternalIdentityRepository;
import com.identity.domain.port.outbound.UserRepository;
import com.identity.domain.valueobject.Email;
import com.identity.domain.valueobject.ExternalIdentity;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class ProvisionExternalUserService implements ProvisionExternalUserUseCase {
    private static final String DEFAULT_ISSUER = "authorization-server";

    private final UserRepository users;
    private final ExternalIdentityRepository externalIdentities;
    private final IdGenerator idGenerator;
    private final String issuer;

    public ProvisionExternalUserService(
            UserRepository users,
            ExternalIdentityRepository externalIdentities,
            IdGenerator idGenerator
    ) {
        this(users, externalIdentities, idGenerator, DEFAULT_ISSUER);
    }

    public ProvisionExternalUserService(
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
    public ExternalUserProvisionResult execute(ProvisionExternalUserCommand command) {
        Objects.requireNonNull(command, "command is required");
        Email email = new Email(command.email());
        String externalId = normalizeExternalId(command.externalId());

        if (externalId != null) {
            Optional<ExternalIdentity> linked = externalIdentities.findByIssuerAndSubject(issuer, externalId);
            if (linked.isPresent()) {
                Id existingUserId = linked.get().userId();
                User user = users.findById(existingUserId).orElseThrow(() -> userNotFound(existingUserId.getValue()));
                return toResult(user, externalId, command.givenName(), command.familyName(), false);
            }
        }

        Optional<User> existingUser = users.findByEmail(email);
        if (existingUser.isPresent()) {
            User user = existingUser.get();
            if (externalId != null) {
                Optional<ExternalIdentity> userLink = externalIdentities.findByUserId(user.getId());
                if (userLink.isEmpty()) {
                    ExternalIdentity identity = ExternalIdentity.link(
                            user.getId(),
                            issuer,
                            externalId,
                            null,
                            null,
                            "scim-provisioner",
                            LocalDateTime.now()
                    );
                    externalIdentities.save(identity);
                }
                user.markExternallyManaged();
                users.save(user);
            }
            return toResult(user, externalId, command.givenName(), command.familyName(), false);
        }

        Id newUserId = idGenerator.generateId();
        User newUser = User.createExternal(newUserId, email);
        User savedUser = users.save(newUser);

        if (externalId != null) {
            ExternalIdentity identity = ExternalIdentity.link(
                    newUserId,
                    issuer,
                    externalId,
                    null,
                    null,
                    "scim-provisioner",
                    LocalDateTime.now()
            );
            externalIdentities.save(identity);
        }

        return toResult(savedUser, externalId, command.givenName(), command.familyName(), true);
    }

    private static String normalizeExternalId(String externalId) {
        if (externalId == null || externalId.isBlank()) {
            return null;
        }
        return externalId.trim();
    }

    private static IdentityServiceException userNotFound(String id) {
        IdentityServiceError error = new IdentityServiceError.UserNotFound(id);
        return new IdentityServiceException(error, "Linked user not found");
    }

    private static ExternalUserProvisionResult toResult(
            User user,
            String externalId,
            String givenName,
            String familyName,
            boolean created
    ) {
        return new ExternalUserProvisionResult(
                user.getId(),
                externalId,
                user.getEmail().value(),
                givenName,
                familyName,
                user.getStatus().name(),
                created
        );
    }
}
