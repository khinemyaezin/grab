package com.grab.service.account.merchant.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetBusinessMerchantApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetC2CApplicationHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.GetMerchantHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMerchantMembersHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMyMerchantsHttpMapper;
import com.grab.service.account.merchant.internal.adapter.inbound.http.mapper.ListMyPendingInvitationsHttpMapper;
import com.grab.service.contract.http.account.merchant.BusinessMerchantApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.C2CApplicationHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantHttpResponse;
import com.grab.service.contract.http.account.merchant.MerchantInvitationHttpResponse;
import com.merchant.application.model.read.GetBusinessMerchantApplicationQuery;
import com.merchant.application.model.read.GetBusinessMerchantApplicationResult;
import com.merchant.application.model.read.GetC2CApplicationQuery;
import com.merchant.application.model.read.GetC2CApplicationResult;
import com.merchant.application.model.read.GetMerchantQuery;
import com.merchant.application.model.read.ListMyMerchantsQuery;
import com.merchant.application.model.read.ListMyPendingInvitationsQuery;
import com.merchant.application.model.write.MerchantAccountResult;
import com.merchant.application.model.write.MerchantInvitationResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/merchants")
public class MerchantApplicantQueryHttpAdapter {

    private final QueryBus queryBus;
    private final GetMerchantHttpMapper getMerchantMapper;
    private final ListMyMerchantsHttpMapper listMyMerchantsMapper;
    private final GetC2CApplicationHttpMapper getC2CAppMapper;
    private final GetBusinessMerchantApplicationHttpMapper getBusinessAppMapper;
    private final ListMyPendingInvitationsHttpMapper listMyInvitationsMapper;

    public MerchantApplicantQueryHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            GetMerchantHttpMapper getMerchantMapper,
            ListMyMerchantsHttpMapper listMyMerchantsMapper,
            GetC2CApplicationHttpMapper getC2CAppMapper,
            GetBusinessMerchantApplicationHttpMapper getBusinessAppMapper,
            ListMyPendingInvitationsHttpMapper listMyInvitationsMapper) {
        this.queryBus = queryBus;
        this.getMerchantMapper = getMerchantMapper;
        this.listMyMerchantsMapper = listMyMerchantsMapper;
        this.getC2CAppMapper = getC2CAppMapper;
        this.getBusinessAppMapper = getBusinessAppMapper;
        this.listMyInvitationsMapper = listMyInvitationsMapper;
    }

    @GetMapping("/me")
    public ResponseEntity<List<MerchantHttpResponse>> listCurrentApplicantMerchants(
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String applicantUserId = actor.platformUserId();
        ListMyMerchantsQuery query = listMyMerchantsMapper.toQuery(applicantUserId);
        List<MerchantAccountResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<MerchantHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<MerchantHttpResponse> responses = results.stream()
                .map(listMyMerchantsMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/applications/me/{merchantId}")
    public ResponseEntity<MerchantHttpResponse> getMyApplication(
            @PathVariable String merchantId,
            @AuthenticationPrincipal AuthenticatedActor actor) {
        if (merchantId == null || merchantId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        String applicantUserId = actor.platformUserId();
        GetMerchantQuery query = getMerchantMapper.toQuery(merchantId, applicantUserId, false, false);
        try {
            MerchantAccountResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            MerchantHttpResponse response = getMerchantMapper.toResponse(result);
            return ResponseEntity.ok(response);
        } catch (DomainException exception) {
            MessageSource messageSource = exception.getMessageSource();
            if (messageSource != null && messageSource.kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw exception;
        }
    }

    @GetMapping("/applications/c2c/me")
    public ResponseEntity<C2CApplicationHttpResponse> getMyC2CApplication(
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String applicantUserId = actor.platformUserId();
        GetC2CApplicationQuery query = getC2CAppMapper.toQuery(applicantUserId);
        try {
            GetC2CApplicationResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            C2CApplicationHttpResponse response = getC2CAppMapper.toResponse(result);
            return ResponseEntity.ok(response);
        } catch (DomainException exception) {
            MessageSource messageSource = exception.getMessageSource();
            if (messageSource != null && messageSource.kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw exception;
        }
    }

    @GetMapping("/applications/business/me")
    public ResponseEntity<BusinessMerchantApplicationHttpResponse> getMyBusinessApplication(
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String applicantUserId = actor.platformUserId();
        GetBusinessMerchantApplicationQuery query = getBusinessAppMapper.toQuery(applicantUserId);
        try {
            GetBusinessMerchantApplicationResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            BusinessMerchantApplicationHttpResponse response = getBusinessAppMapper.toResponse(result);
            return ResponseEntity.ok(response);
        } catch (DomainException exception) {
            MessageSource messageSource = exception.getMessageSource();
            if (messageSource != null && messageSource.kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw exception;
        }
    }

    @GetMapping("/invitations/me")
    public ResponseEntity<List<MerchantInvitationHttpResponse>> listMyPendingInvitations(
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String userId = actor.platformUserId();
        String userEmail = actor.email();
        ListMyPendingInvitationsQuery query = listMyInvitationsMapper.toQuery(userId, userEmail);
        List<MerchantInvitationResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<MerchantInvitationHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<MerchantInvitationHttpResponse> responses = results.stream()
                .map(listMyInvitationsMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }
}
