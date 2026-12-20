package com.grab.service.authorizationserver.core.user;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainError;
import com.grab.service.authorizationserver.domain.exception.AuthorizationDomainException;
import com.grab.service.authorizationserver.domain.policy.ContextSelectionPolicy;
import com.grab.service.authorizationserver.port.outbound.ScimClientPort;
import com.grab.service.contract.http.account.scim.ScimAccessContext;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.grab.service.contract.http.account.scim.ScimUser;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

@Service
public class ContextSelectionService {
    private static final Logger LOG = Loggers.getLogger(ContextSelectionService.class);

    private final IamUserRepository users;
    private final IamAccessContextRepository contextRepo;
    private final ScimClientPort scimClient;

    public ContextSelectionService(
            IamUserRepository users,
            IamAccessContextRepository contextRepo,
            ScimClientPort scimClient
    ) {
        this.users = users;
        this.contextRepo = contextRepo;
        this.scimClient = scimClient;
    }

    public ContextSelectionView loadSelectionView(String iamUserId) {
        IamUser user = findRequiredUser(iamUserId);
        List<IamAccessContext> contexts = getOrSyncContexts(iamUserId);
        Optional<SelectedContext> automatic = resolveSingleOrOnboarding(user, contexts);
        return new ContextSelectionView(user, contexts, automatic);
    }

    public List<IamAccessContext> getOrSyncContexts(String iamUserId) {
        IamUser user = findRequiredUser(iamUserId);
        String lookupId = resolveOrBackfillPlatformUserId(user);
        try {
            List<IamAccessContext> synced = fetchAndStoreContexts(iamUserId, lookupId);
            if (synced != null) {
                return synced;
            }
        } catch (RuntimeException exception) {
            LOG.warn("Failed to sync access contexts from account-service over SCIM: {}", exception.getMessage());
        }
        return contextRepo.findByUserId(iamUserId);
    }

    public List<IamAccessContext> getOrSyncContextsFailClosed(String iamUserId) {
        IamUser user = findRequiredUser(iamUserId);
        String lookupId = resolveOrBackfillPlatformUserId(user);
        List<IamAccessContext> synced = fetchAndStoreContexts(iamUserId, lookupId);
        if (synced == null) {
            AuthorizationDomainError error = new AuthorizationDomainError.ContextSyncUnavailable();
            throw new AuthorizationDomainException(error, "Unable to verify live access contexts.");
        }
        return synced;
    }

    public SelectedContext resolveSelection(String iamUserId, String assignmentId) {
        IamUser user = findRequiredUser(iamUserId);
        List<IamAccessContext> available = getOrSyncContexts(iamUserId);
        IamAccessContext matched = findMatchingContext(available, assignmentId)
                .orElseThrow(() -> {
                    AuthorizationDomainError error = new AuthorizationDomainError.InvalidContextSelection(assignmentId);
                    return new AuthorizationDomainException(error, "Invalid assignment ID: " + assignmentId);
                });
        String platformUserId = resolvePlatformUserId(user);
        return toSelectedContext(matched, platformUserId);
    }

    public boolean isSelectedContextLive(String iamUserId, SelectedContext selected) {
        if (selected == null || selected.onboarding()) {
            return true;
        }
        String assignmentId = selected.assignmentId();
        if (assignmentId == null || assignmentId.isBlank()) {
            return true;
        }
        if (iamUserId == null || iamUserId.isBlank()) {
            return false;
        }
        try {
            List<IamAccessContext> available = getOrSyncContextsFailClosed(iamUserId);
            for (IamAccessContext context : available) {
                if (assignmentId.equals(context.assignmentId()) && Objects.equals(selected.role(), context.role())) {
                    return true;
                }
            }
            return false;
        } catch (RuntimeException exception) {
            LOG.warn("Failing closed on live context check for iamUserId={}: {}", iamUserId, exception.getMessage());
            return false;
        }
    }

    public Optional<SelectedContext> resolveAutomaticOrRequested(String iamUserId, String requestedAssignmentId) {
        Optional<IamUser> userOptional = users.findById(iamUserId);
        IamUser user = userOptional.orElse(null);
        String platformUserId = resolvePlatformUserId(user, iamUserId);
        List<IamAccessContext> available = getOrSyncContexts(iamUserId);

        if (requestedAssignmentId != null && !requestedAssignmentId.isBlank()) {
            Optional<IamAccessContext> requested = findMatchingContext(available, requestedAssignmentId);
            if (requested.isPresent()) {
                IamAccessContext matched = requested.get();
                SelectedContext preselected = toSelectedContext(matched, platformUserId);
                return Optional.of(preselected);
            }
            LOG.warn("Requested access context assignment was rejected; falling back to context selection: {}",
                    requestedAssignmentId);
        }

        return resolveSingleOrOnboarding(platformUserId, available);
    }

    public Optional<SelectedContext> resolveSingleOrOnboarding(IamUser user, List<IamAccessContext> contexts) {
        String platformUserId = resolvePlatformUserId(user);
        return resolveSingleOrOnboarding(platformUserId, contexts);
    }

    private List<IamAccessContext> fetchAndStoreContexts(String iamUserId, String lookupId) {
        ScimAccessContextExtension extension = scimClient.getUserAccessContexts(lookupId);
        if (extension == null || extension.contexts() == null) {
            return null;
        }
        List<IamAccessContext> synced = new ArrayList<>();
        for (ScimAccessContext scimCtx : extension.contexts()) {
            synced.add(new IamAccessContext(
                    UUID.randomUUID().toString(),
                    iamUserId,
                    scimCtx.assignmentId(),
                    scimCtx.scopeKey(),
                    scimCtx.scopeId(),
                    scimCtx.role(),
                    scimCtx.displayName(),
                    scimCtx.authorities(),
                    Instant.now()
            ));
        }
        contextRepo.replaceUserContexts(iamUserId, synced);
        return synced;
    }

    private Optional<SelectedContext> resolveSingleOrOnboarding(String platformUserId, List<IamAccessContext> contexts) {
        ContextSelectionPolicy.Decision<IamAccessContext> decision = ContextSelectionPolicy.decide(contexts);
        return switch (decision.outcome()) {
            case ONBOARDING -> Optional.of(SelectedContext.onboarding(platformUserId));
            case AUTO_SELECT -> decision.selectedContext().map(single -> toSelectedContext(single, platformUserId));
            case PROMPT_SELECTION -> Optional.empty();
        };
    }

    private Optional<IamAccessContext> findMatchingContext(List<IamAccessContext> contexts, String assignmentId) {
        for (IamAccessContext context : contexts) {
            if (assignmentId.equals(context.assignmentId())) {
                return Optional.of(context);
            }
        }
        return Optional.empty();
    }

    private IamUser findRequiredUser(String iamUserId) {
        return users.findById(iamUserId).orElseThrow(() -> {
            AuthorizationDomainError error = new AuthorizationDomainError.AccountNotFound(iamUserId);
            return new AuthorizationDomainException(error, "User not found for ID: " + iamUserId);
        });
    }

    private String resolvePlatformUserId(IamUser user) {
        return resolvePlatformUserId(user, user.id());
    }

    private String resolvePlatformUserId(IamUser user, String fallbackId) {
        if (user == null) {
            return fallbackId;
        }
        String platformUserId = user.platformUserId();
        if (platformUserId == null || platformUserId.isBlank()) {
            return user.id();
        }
        return platformUserId;
    }

    private SelectedContext toSelectedContext(IamAccessContext context, String platformUserId) {
        return new SelectedContext(
                context.assignmentId(),
                platformUserId,
                context.scopeKey(),
                context.scopeId(),
                context.role(),
                context.displayName(),
                context.authorities(),
                false
        );
    }

    private String resolveOrBackfillPlatformUserId(IamUser user) {
        String existingId = user.platformUserId();
        if (existingId != null && !existingId.isBlank()) {
            return existingId;
        }
        String iamUserId = user.id();
        try {
            ScimUser found = scimClient.getUser(iamUserId);
            if (found != null && found.id() != null && !found.id().isBlank()) {
                users.updatePlatformUserId(iamUserId, found.id());
                return found.id();
            }
        } catch (RuntimeException exception) {
            LOG.warn("Failed to backfill platformUserId for {}: {}", iamUserId, exception.getMessage());
        }
        return iamUserId;
    }

    public record ContextSelectionView(
            IamUser user,
            List<IamAccessContext> contexts,
            Optional<SelectedContext> automaticSelection
    ) {
    }
}
