package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.framework.exception.DomainException;
import com.grab.framework.exception.ErrorCategory;
import com.grab.framework.exception.MessageSource;
import com.grab.security.core.AuthenticatedActor;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.GetUserProfileHttpMapper;
import com.grab.service.contract.http.account.identity.UserDetailHttpResponse;
import com.identity.application.model.read.GetUserProfileQuery;
import com.identity.application.model.read.GetUserProfileResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/identity/users/me")
public class IdentitySelfProfileHttpAdapter {

    private final QueryBus queryBus;
    private final GetUserProfileHttpMapper getUserProfileMapper;

    public IdentitySelfProfileHttpAdapter(
            @Qualifier("accountQueryBus") QueryBus queryBus,
            GetUserProfileHttpMapper getUserProfileMapper) {
        this.queryBus = queryBus;
        this.getUserProfileMapper = getUserProfileMapper;
    }

    @GetMapping
    public ResponseEntity<UserDetailHttpResponse> getCurrentUserProfile(
            @AuthenticationPrincipal AuthenticatedActor actor) {
        String platformUserId = actor.platformUserId();
        GetUserProfileQuery query = getUserProfileMapper.toQuery(platformUserId);
        try {
            GetUserProfileResult result = queryBus.dispatch(query);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            UserDetailHttpResponse response = getUserProfileMapper.toResponse(result);
            return ResponseEntity.ok(response);
        } catch (DomainException exception) {
            MessageSource messageSource = exception.getMessageSource();
            if (messageSource != null && messageSource.kind() == ErrorCategory.NOT_FOUND) {
                return ResponseEntity.notFound().build();
            }
            throw exception;
        }
    }
}
