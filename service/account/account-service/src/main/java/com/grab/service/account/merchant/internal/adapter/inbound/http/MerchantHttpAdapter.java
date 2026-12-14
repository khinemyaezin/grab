package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.security.core.AuthenticatedActor;
import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeMerchantLifecycleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetMerchantHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantReviewQueueHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.StartMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.SubmitMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateMerchantProfileHttpMapper;
import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.StartMerchantHttpRequest;
import com.grab.service.contract.http.account.merchant.UpdateMerchantProfileHttpRequest;
import com.merchant.application.model.read.GetMerchantQuery;
import com.merchant.application.model.read.ListMerchantReviewQueueQuery;
import com.merchant.application.model.write.ChangeMerchantLifecycleCommand;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.StartMerchantApplicationCommand;
import com.merchant.application.model.write.SubmitMerchantApplicationCommand;
import com.merchant.application.model.write.UpdateMerchantProfileCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/merchants")
public class MerchantHttpAdapter {

    private final CommandBus commandBus;
    private final QueryBus queryBus;
    private final StartMerchantApplicationHttpMapper startAppMapper;
    private final SubmitMerchantApplicationHttpMapper submitAppMapper;
    private final ChangeMerchantLifecycleHttpMapper lifecycleMapper;
    private final UpdateMerchantProfileHttpMapper updateProfileMapper;
    private final GetMerchantHttpMapper getMerchantMapper;
    private final ListMerchantReviewQueueHttpMapper listReviewQueueMapper;

    public MerchantHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            StartMerchantApplicationHttpMapper startAppMapper,
            SubmitMerchantApplicationHttpMapper submitAppMapper,
            ChangeMerchantLifecycleHttpMapper lifecycleMapper,
            UpdateMerchantProfileHttpMapper updateProfileMapper,
            GetMerchantHttpMapper getMerchantMapper,
            ListMerchantReviewQueueHttpMapper listReviewQueueMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.startAppMapper = startAppMapper;
        this.submitAppMapper = submitAppMapper;
        this.lifecycleMapper = lifecycleMapper;
        this.updateProfileMapper = updateProfileMapper;
        this.getMerchantMapper = getMerchantMapper;
        this.listReviewQueueMapper = listReviewQueueMapper;
    }

    @PostMapping("/applications")
    public ResponseEntity<MerchantHttpResponse> startApplication(
            @RequestBody StartMerchantHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String applicantUserId = actor.platformUserId();
        StartMerchantHttpRequest normalized = new StartMerchantHttpRequest(
                applicantUserId,
                request.businessType(),
                request.displayName(),
                request.primaryMarketCountryCode()
        );
        StartMerchantApplicationCommand command = startAppMapper.toCommand(normalized);
        MerchantAccountResult result = commandBus.dispatch(command);
        MerchantHttpResponse response = startAppMapper.toResponse(result);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{merchantId}/submit")
    public ResponseEntity<MerchantHttpResponse> submitApplication(
            @PathVariable String merchantId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String authenticatedUserId = actor.platformUserId();
        SubmitMerchantApplicationCommand command = submitAppMapper.toCommand(merchantId, authenticatedUserId);
        MerchantAccountResult result = commandBus.dispatch(command);
        MerchantHttpResponse response = submitAppMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{merchantId}/approve")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY)
    public ResponseEntity<MerchantHttpResponse> approveMerchant(
            @PathVariable String merchantId,
            @RequestParam(required = false) String actorId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String resolvedActorId = resolveActorId(actor, actorId);
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, resolvedActorId, ChangeMerchantLifecycleCommand.Action.APPROVE, null
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/reject")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY)
    public ResponseEntity<MerchantHttpResponse> rejectMerchant(
            @PathVariable String merchantId,
            @RequestParam(required = false) String actorId,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String resolvedActorId = resolveActorId(actor, actorId);
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, resolvedActorId, ChangeMerchantLifecycleCommand.Action.REJECT, reason
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/request-changes")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY)
    public ResponseEntity<MerchantHttpResponse> requestChanges(
            @PathVariable String merchantId,
            @RequestParam(required = false) String actorId,
            @RequestParam(required = false) String comments,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String resolvedActorId = resolveActorId(actor, actorId);
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, resolvedActorId, ChangeMerchantLifecycleCommand.Action.REQUEST_CHANGES, comments
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/suspend")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY)
    public ResponseEntity<MerchantHttpResponse> suspendMerchant(
            @PathVariable String merchantId,
            @RequestParam(required = false) String actorId,
            @RequestParam(required = false) String reason,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String resolvedActorId = resolveActorId(actor, actorId);
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, resolvedActorId, ChangeMerchantLifecycleCommand.Action.SUSPEND, reason
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/reactivate")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY)
    public ResponseEntity<MerchantHttpResponse> reactivateMerchant(
            @PathVariable String merchantId,
            @RequestParam(required = false) String actorId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String resolvedActorId = resolveActorId(actor, actorId);
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, resolvedActorId, ChangeMerchantLifecycleCommand.Action.REACTIVATE, null
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/close")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY)
    public ResponseEntity<MerchantHttpResponse> closeMerchant(
            @PathVariable String merchantId,
            @RequestParam(required = false) String actorId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String resolvedActorId = resolveActorId(actor, actorId);
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, resolvedActorId, ChangeMerchantLifecycleCommand.Action.CLOSE, null
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PutMapping("/{merchantId}/profile")
    public ResponseEntity<MerchantHttpResponse> updateProfile(
            @PathVariable String merchantId,
            @RequestBody UpdateMerchantProfileHttpRequest request,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String authenticatedUserId = actor.platformUserId();
        UpdateMerchantProfileHttpRequest normalized = new UpdateMerchantProfileHttpRequest(
                merchantId,
                authenticatedUserId,
                request.legalName(),
                request.displayName(),
                request.registrationCountryCode(),
                request.registrationNumber(),
                request.contactEmail(),
                request.contactPhone(),
                request.addressLine1(),
                request.addressLine2(),
                request.addressCity(),
                request.addressRegion(),
                request.addressPostalCode(),
                request.addressCountryCode()
        );
        UpdateMerchantProfileCommand command = updateProfileMapper.toCommand(merchantId, normalized);
        MerchantAccountResult result = commandBus.dispatch(command);
        MerchantHttpResponse response = updateProfileMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{merchantId}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<MerchantHttpResponse> findMerchantById(
            @PathVariable String merchantId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        if (merchantId == null || merchantId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        String authenticatedUserId = actor.platformUserId();
        GetMerchantQuery query = getMerchantMapper.toQuery(merchantId, authenticatedUserId, false, true);
        try {
            MerchantAccountResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            MerchantHttpResponse response = getMerchantMapper.toResponse(result);
            return ResponseEntity.ok(response);
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping("/review-queue")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY)
    public ResponseEntity<List<MerchantHttpResponse>> listReviewQueue(@RequestParam(required = false) String status) {
        ListMerchantReviewQueueQuery query = listReviewQueueMapper.toQuery(status);
        List<MerchantAccountResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(listReviewQueueMapper::toResponse).toList());
    }

    private static String resolveActorId(AuthenticatedActor actor, String fallbackActorId) {
        if (actor != null && actor.platformUserId() != null && !actor.platformUserId().isBlank()) {
            return actor.platformUserId();
        }
        return fallbackActorId;
    }
}
