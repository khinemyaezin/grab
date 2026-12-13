package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.security.core.scope.RequireScope;
import com.grab.framework.cqrs.command.CommandBus;
import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.merchant.application.security.MerchantScopeManifest;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ChangeMerchantLifecycleHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetC2CApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetFirstPartyRetailerApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetMerchantHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantReviewQueueHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMyMerchantsHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.StartMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.SubmitMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.UpdateMerchantProfileHttpMapper;
import com.grab.service.contract.http.account.merchant.C2CApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.FirstPartyApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.StartMerchantHttpRequest;
import com.grab.service.contract.http.account.merchant.UpdateMerchantProfileHttpRequest;
import com.merchant.application.model.read.GetC2CApplicationQuery;
import com.merchant.application.model.read.GetC2CApplicationResult;
import com.merchant.application.model.read.GetFirstPartyRetailerApplicationQuery;
import com.merchant.application.model.read.GetFirstPartyRetailerApplicationResult;
import com.merchant.application.model.read.GetMerchantQuery;
import com.merchant.application.model.read.ListMerchantReviewQueueQuery;
import com.merchant.application.model.read.ListMyMerchantsQuery;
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
    private final ListMyMerchantsHttpMapper listMyMerchantsMapper;
    private final GetC2CApplicationHttpMapper getC2CAppMapper;
    private final GetFirstPartyRetailerApplicationHttpMapper getFirstPartyAppMapper;

    public MerchantHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            @Qualifier("accountQueryBus") QueryBus queryBus,
            StartMerchantApplicationHttpMapper startAppMapper,
            SubmitMerchantApplicationHttpMapper submitAppMapper,
            ChangeMerchantLifecycleHttpMapper lifecycleMapper,
            UpdateMerchantProfileHttpMapper updateProfileMapper,
            GetMerchantHttpMapper getMerchantMapper,
            ListMerchantReviewQueueHttpMapper listReviewQueueMapper,
            ListMyMerchantsHttpMapper listMyMerchantsMapper,
            GetC2CApplicationHttpMapper getC2CAppMapper,
            GetFirstPartyRetailerApplicationHttpMapper getFirstPartyAppMapper) {
        this.commandBus = commandBus;
        this.queryBus = queryBus;
        this.startAppMapper = startAppMapper;
        this.submitAppMapper = submitAppMapper;
        this.lifecycleMapper = lifecycleMapper;
        this.updateProfileMapper = updateProfileMapper;
        this.getMerchantMapper = getMerchantMapper;
        this.listReviewQueueMapper = listReviewQueueMapper;
        this.listMyMerchantsMapper = listMyMerchantsMapper;
        this.getC2CAppMapper = getC2CAppMapper;
        this.getFirstPartyAppMapper = getFirstPartyAppMapper;
    }

    @PostMapping("/applications")
    public ResponseEntity<MerchantHttpResponse> startApplication(@RequestBody StartMerchantHttpRequest request) {
        StartMerchantApplicationCommand command = startAppMapper.toCommand(request);
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.status(HttpStatus.CREATED).body(startAppMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/submit")
    public ResponseEntity<MerchantHttpResponse> submitApplication(
            @PathVariable String merchantId,
            @RequestParam String applicantUserId) {
        SubmitMerchantApplicationCommand command = submitAppMapper.toCommand(merchantId, applicantUserId);
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(submitAppMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/approve")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<MerchantHttpResponse> approveMerchant(
            @PathVariable String merchantId,
            @RequestParam String actorId) {
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, actorId, ChangeMerchantLifecycleCommand.Action.APPROVE, null
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/reject")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<MerchantHttpResponse> rejectMerchant(
            @PathVariable String merchantId,
            @RequestParam String actorId,
            @RequestParam(required = false) String reason) {
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, actorId, ChangeMerchantLifecycleCommand.Action.REJECT, reason
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/request-changes")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<MerchantHttpResponse> requestChanges(
            @PathVariable String merchantId,
            @RequestParam String actorId,
            @RequestParam(required = false) String comments) {
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, actorId, ChangeMerchantLifecycleCommand.Action.REQUEST_CHANGES, comments
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/suspend")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<MerchantHttpResponse> suspendMerchant(
            @PathVariable String merchantId,
            @RequestParam String actorId,
            @RequestParam(required = false) String reason) {
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, actorId, ChangeMerchantLifecycleCommand.Action.SUSPEND, reason
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/reactivate")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<MerchantHttpResponse> reactivateMerchant(
            @PathVariable String merchantId,
            @RequestParam String actorId) {
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, actorId, ChangeMerchantLifecycleCommand.Action.REACTIVATE, null
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PostMapping("/{merchantId}/close")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<MerchantHttpResponse> closeMerchant(
            @PathVariable String merchantId,
            @RequestParam String actorId) {
        ChangeMerchantLifecycleCommand command = lifecycleMapper.toCommand(
                merchantId, actorId, ChangeMerchantLifecycleCommand.Action.CLOSE, null
        );
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(lifecycleMapper.toResponse(result));
    }

    @PutMapping("/{merchantId}/profile")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<MerchantHttpResponse> updateProfile(
            @PathVariable String merchantId,
            @RequestBody UpdateMerchantProfileHttpRequest request) {
        UpdateMerchantProfileCommand command = updateProfileMapper.toCommand(merchantId, request);
        MerchantAccountResult result = commandBus.dispatch(command);
        return ResponseEntity.ok(updateProfileMapper.toResponse(result));
    }

    @GetMapping("/{merchantId}")
    @RequireScope(allowedScopes = MerchantScopeManifest.ACCOUNT_SCOPE_KEY, scopeId = "merchantId")
    public ResponseEntity<MerchantHttpResponse> findMerchantById(
            @PathVariable String merchantId,
            @RequestParam(required = false) String actorId,
            @RequestParam(defaultValue = "false") boolean reviewerAccess,
            @RequestParam(defaultValue = "false") boolean scopedAccess) {
        if (merchantId == null || merchantId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        GetMerchantQuery query = getMerchantMapper.toQuery(merchantId, actorId, reviewerAccess, scopedAccess);
        try {
            MerchantAccountResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getMerchantMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping("/by-applicant/{applicantUserId}")
    public ResponseEntity<List<MerchantHttpResponse>> listMyMerchants(@PathVariable String applicantUserId) {
        ListMyMerchantsQuery query = listMyMerchantsMapper.toQuery(applicantUserId);
        List<MerchantAccountResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(listMyMerchantsMapper::toResponse).toList());
    }

    @GetMapping("/review-queue")
    @RequireScope(allowedScopes = {
            AccountAuthorizationConfig.IDENTITY_PLATFORM_SCOPE_KEY,
            MerchantScopeManifest.ACCOUNT_SCOPE_KEY,
            MerchantScopeManifest.STOREFRONT_SCOPE_KEY
    })
    public ResponseEntity<List<MerchantHttpResponse>> listReviewQueue(@RequestParam(required = false) String status) {
        ListMerchantReviewQueueQuery query = listReviewQueueMapper.toQuery(status);
        List<MerchantAccountResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            return ResponseEntity.ok(Collections.emptyList());
        }
        return ResponseEntity.ok(results.stream().map(listReviewQueueMapper::toResponse).toList());
    }

    @GetMapping("/applications/c2c/{applicantUserId}")
    public ResponseEntity<C2CApplicationHttpResponse> getC2CApplication(@PathVariable String applicantUserId) {
        try {
            GetC2CApplicationQuery query = getC2CAppMapper.toQuery(applicantUserId);
            GetC2CApplicationResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getC2CAppMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }

    @GetMapping("/applications/first-party/{applicantUserId}")
    public ResponseEntity<FirstPartyApplicationHttpResponse> getFirstPartyApplication(@PathVariable String applicantUserId) {
        try {
            GetFirstPartyRetailerApplicationQuery query = getFirstPartyAppMapper.toQuery(applicantUserId);
            GetFirstPartyRetailerApplicationResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(getFirstPartyAppMapper.toResponse(result));
        } catch (DomainException e) {
            if (e.getMessageSource() != null && e.getMessageSource().kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw e;
        }
    }
}
