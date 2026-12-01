package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ResolveActiveSubjectHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.VerifyAccountCredentialsHttpMapper;
import com.grab.service.contract.http.account.identity.AccountSubjectHttpResponse;
import com.grab.service.contract.http.account.identity.VerifyAccountCredentialsHttpRequest;
import com.identity.application.model.read.ActiveSubjectView;
import com.identity.application.model.read.ResolveActiveSubjectQuery;
import com.identity.application.model.read.VerifiedSeller;
import com.identity.application.model.read.VerifySellerCredentialsQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/identity/account-auth")
public class AccountAuthenticationHttpAdapter {

    private final QueryBus queryBus;
    private final VerifyAccountCredentialsHttpMapper verifyMapper;
    private final ResolveActiveSubjectHttpMapper resolveMapper;

    public AccountAuthenticationHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            VerifyAccountCredentialsHttpMapper verifyMapper,
            ResolveActiveSubjectHttpMapper resolveMapper) {
        this.queryBus = queryBus;
        this.verifyMapper = verifyMapper;
        this.resolveMapper = resolveMapper;
    }

    @PostMapping("/verify")
    public ResponseEntity<AccountSubjectHttpResponse> verify(@RequestBody VerifyAccountCredentialsHttpRequest request) {
        VerifySellerCredentialsQuery query = verifyMapper.toQuery(request);
        VerifiedSeller result = queryBus.dispatch(query);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(verifyMapper.toResponse(result));
    }

    @GetMapping("/subjects/{userId}")
    public ResponseEntity<AccountSubjectHttpResponse> resolve(@PathVariable String userId) {
        if (userId == null || userId.isBlank()) {
            return ResponseEntity.notFound().build();
        }
        ResolveActiveSubjectQuery query = resolveMapper.toQuery(userId);
        ActiveSubjectView result = queryBus.dispatch(query);
        if (result == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(resolveMapper.toResponse(result));
    }
}
