package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ListAccessContextsHttpMapper;
import com.grab.service.contract.http.account.identity.AccessContextHttpResponse;
import com.identity.application.model.read.AccessContextResult;
import com.identity.application.model.read.ListAccessContextsQuery;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/internal/v1/identity/access/me")
public class IdentitySelfAccessHttpAdapter {

    private final QueryBus queryBus;
    private final ListAccessContextsHttpMapper listContextsMapper;

    public IdentitySelfAccessHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            ListAccessContextsHttpMapper listContextsMapper) {
        this.queryBus = queryBus;
        this.listContextsMapper = listContextsMapper;
    }

    @GetMapping("/contexts")
    public ResponseEntity<List<AccessContextHttpResponse>> listCurrentUserContexts(
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String platformUserId = actor.platformUserId();
        ListAccessContextsQuery query = listContextsMapper.toQuery(platformUserId);
        List<AccessContextResult> results = queryBus.dispatch(query);
        if (results == null || results.isEmpty()) {
            List<AccessContextHttpResponse> empty = Collections.emptyList();
            return ResponseEntity.ok(empty);
        }
        List<AccessContextHttpResponse> responses = results.stream()
                .map(listContextsMapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }
}
