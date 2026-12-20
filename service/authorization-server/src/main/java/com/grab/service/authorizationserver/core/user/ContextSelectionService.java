package com.grab.service.authorizationserver.core.user;

import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.service.authorizationserver.port.outbound.ScimClientPort;
import com.grab.service.contract.http.account.scim.ScimAccessContext;
import com.grab.service.contract.http.account.scim.ScimAccessContextExtension;
import com.grab.service.contract.http.account.scim.ScimUser;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.*;

@Service
public class ContextSelectionService {
    private static final Logger LOG = Loggers.getLogger(ContextSelectionService.class);

    private final IamUserRepository users;
    private final IamAccessContextRepository contextRepo;
    private final ScimClientPort scimClient;

    public ContextSelectionService(IamUserRepository users,
                                   IamAccessContextRepository contextRepo,
                                   ScimClientPort scimClient) {
        this.users = users;
        this.contextRepo = contextRepo;
        this.scimClient = scimClient;
    }

    public List<IamAccessContext> getOrSyncContexts(String iamUserId) {
        IamUser user = users.findById(iamUserId)
                .orElseThrow(() -> new IllegalArgumentException("User not found for ID: " + iamUserId));

        String lookupId = resolveOrBackfillPlatformUserId(user);

        try {
            ScimAccessContextExtension extension = scimClient.getUserAccessContexts(lookupId);
            if (extension != null && extension.contexts() != null) {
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
        } catch (Exception e) {
            LOG.warn("Failed to sync access contexts from account-service over SCIM: {}", e.getMessage());
        }

        return contextRepo.findByUserId(iamUserId);
    }

    public SelectedContext resolveSelection(String iamUserId, String assignmentId) {
        IamUser user = findRequiredUser(iamUserId);
        List<IamAccessContext> available = getOrSyncContexts(iamUserId);
        IamAccessContext matched = findMatchingContext(available, assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("Invalid assignment ID: " + assignmentId));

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
        List<IamAccessContext> available = getOrSyncContexts(iamUserId);
        for (IamAccessContext context : available) {
            if (assignmentId.equals(context.assignmentId()) && Objects.equals(selected.role(), context.role())) {
                return true;
            }
        }
        return false;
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

    private Optional<SelectedContext> resolveSingleOrOnboarding(String platformUserId, List<IamAccessContext> contexts) {
        if (contexts.isEmpty()) {
            SelectedContext onboarding = SelectedContext.onboarding(platformUserId);
            return Optional.of(onboarding);
        }
        if (contexts.size() == 1) {
            IamAccessContext single = contexts.getFirst();
            SelectedContext selected = toSelectedContext(single, platformUserId);
            return Optional.of(selected);
        }
        return Optional.empty();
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
        Optional<IamUser> userOptional = users.findById(iamUserId);
        return userOptional.orElseThrow(() -> new IllegalArgumentException("User not found for ID: " + iamUserId));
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
        } catch (Exception exception) {
            LOG.warn("Failed to backfill platformUserId for {}: {}", iamUserId, exception.getMessage());
        }
        return iamUserId;
    }
}
