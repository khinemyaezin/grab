package com.identity.application.service;

import com.grab.framework.id.Id;
import com.grab.framework.id.IdGenerator;
import com.grab.security.core.AccessContext;
import com.grab.security.core.AuthenticatedActor;
import com.identity.application.model.read.AccessContextResult;
import com.identity.application.model.read.ResolveSellerAccessQuery;
import com.identity.application.model.read.SellerAccessResult;
import com.identity.application.model.read.SellerAuthenticationResult;
import com.identity.application.port.inbound.ResolveSellerAccessUseCase;
import com.identity.application.port.outbound.IdentityLookupQueryPort;
import com.identity.application.port.outbound.SellerIdentityStateReader;
import com.identity.application.port.outbound.SellerScopeLifecyclePort;
import com.identity.application.port.outbound.SellerScopeLifecyclePort.ScopeRevision;
import com.identity.domain.exception.IdentityDomainValidationException;
import com.identity.domain.policy.ContextResolutionPolicy;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public final class ResolveSellerAccessService implements ResolveSellerAccessUseCase {
    private final IdentityLookupQueryPort identities;
    private final SellerIdentityStateReader stateReader;
    private final SellerScopeLifecyclePort scopes;
    private final IdGenerator ids;
    private final String trustedNativeIssuer;

    public ResolveSellerAccessService(
            IdentityLookupQueryPort identities,
            SellerIdentityStateReader stateReader,
            SellerScopeLifecyclePort scopes,
            IdGenerator ids,
            String trustedNativeIssuer
    ) {
        this.identities = identities;
        this.stateReader = stateReader;
        this.scopes = scopes;
        this.ids = ids;
        this.trustedNativeIssuer = trustedNativeIssuer;
    }

    @Override
    public SellerAccessResult execute(ResolveSellerAccessQuery query) {
        Optional<AuthenticatedActor> identity;
        try {
            boolean isNative = trustedNativeIssuer != null
                    && !trustedNativeIssuer.isBlank()
                    && trustedNativeIssuer.equals(query.issuer());
            identity = isNative
                    ? identities.resolveByPlatformUserId(query.issuer(), query.subject(), null)
                    : identities.resolveByExternalIdentity(query.issuer(), query.subject(), Set.of(), null);
        } catch (IdentityDomainValidationException exception) {
            return empty(SellerAccessResult.Status.INACTIVE_IDENTITY);
        }
        if (identity.isEmpty()) {
            return empty(SellerAccessResult.Status.UNKNOWN_IDENTITY);
        }

        AuthenticatedActor actor = identity.orElseThrow();
        boolean chooseSingle = query.intent() == ResolveSellerAccessQuery.Intent.INITIAL;
        if (chooseSingle && query.assignmentId() != null) {
            return empty(SellerAccessResult.Status.INVALID_CONTEXT);
        }
        if (query.intent() == ResolveSellerAccessQuery.Intent.REVALIDATE && query.assignmentId() == null) {
            return emptyState(actor, null);
        }

        Id assignment = chooseSingle ? null : query.assignmentId();
        Id userId = ids.convertIdFrom(actor.platformUserId());
        SellerAuthenticationResult state = resolveAuthentication(userId, assignment, chooseSingle);
        if (state == null) {
            SellerAccessResult.Status status = query.intent() == ResolveSellerAccessQuery.Intent.SELECT
                    ? SellerAccessResult.Status.DENIED
                    : SellerAccessResult.Status.INVALID_CONTEXT;
            return empty(status);
        }
        Id resolvedUserId = ids.convertIdFrom(state.userId());
        Id assignmentId = state.assignmentId() == null ? null : ids.convertIdFrom(state.assignmentId());
        Id scopeId = state.scopeId() == null ? null : ids.convertIdFrom(state.scopeId());
        return new SellerAccessResult(
                SellerAccessResult.Status.ACTIVE,
                resolvedUserId,
                state.email(),
                state.authenticationVersion(),
                assignmentId,
                state.scopeKey(),
                scopeId,
                state.roles(),
                state.authorities(),
                state.merchantRevision(),
                state.storefrontRevision()
        );
    }

    private SellerAuthenticationResult resolveAuthentication(Id userId, Id assignmentId, boolean selectSingle) {
        if (!selectSingle) {
            return resolveContext(userId, assignmentId);
        }
        List<AccessContextResult> available = stateReader.listContexts(userId);
        List<SellerAuthenticationResult> valid = new ArrayList<>();
        for (AccessContextResult candidate : available) {
            Id candidateId = ids.convertIdFrom(candidate.assignmentId());
            SellerAuthenticationResult resolved = resolveContext(userId, candidateId);
            if (resolved != null) {
                valid.add(resolved);
            }
            if (valid.size() > 1) {
                break;
            }
        }
        Optional<SellerAuthenticationResult> single = ContextResolutionPolicy.resolveSingle(valid);
        if (single.isPresent()) {
            return single.get();
        }
        return resolveContext(userId, null);
    }

    private SellerAuthenticationResult resolveContext(Id userId, Id assignmentId) {
        Optional<AuthenticatedActor> found = stateReader.resolve(userId, assignmentId);
        if (found.isEmpty()) {
            return null;
        }
        AuthenticatedActor actor = found.orElseThrow();
        AccessContext context = actor.accessContext();
        if (context == null) {
            return new SellerAuthenticationResult(
                    actor.platformUserId(),
                    actor.email(),
                    "ACTIVE",
                    actor.authenticationVersion(),
                    null,
                    null,
                    null,
                    actor.roles(),
                    actor.authorities(),
                    0,
                    0
            );
        }
        Id scopeId = ids.convertIdFrom(context.scopeId());
        Optional<ScopeRevision> state = scopes.find(context.scopeKey(), scopeId);
        if (state.isEmpty()) {
            return null;
        }
        ScopeRevision revision = state.orElseThrow();
        return new SellerAuthenticationResult(
                actor.platformUserId(),
                actor.email(),
                "ACTIVE",
                actor.authenticationVersion(),
                context.assignmentId(),
                context.scopeKey(),
                context.scopeId(),
                actor.roles(),
                actor.authorities(),
                revision.merchantRevision(),
                revision.storefrontRevision()
        );
    }

    private SellerAccessResult emptyState(AuthenticatedActor actor, Id assignmentId) {
        Id userId = ids.convertIdFrom(actor.platformUserId());
        return new SellerAccessResult(
                SellerAccessResult.Status.ACTIVE,
                userId,
                actor.email(),
                actor.authenticationVersion(),
                assignmentId,
                null,
                null,
                Set.of(),
                Set.of(),
                0,
                0
        );
    }

    private SellerAccessResult empty(SellerAccessResult.Status status) {
        return new SellerAccessResult(
                status,
                null,
                null,
                0,
                null,
                null,
                null,
                Set.of(),
                Set.of(),
                0,
                0
        );
    }
}
