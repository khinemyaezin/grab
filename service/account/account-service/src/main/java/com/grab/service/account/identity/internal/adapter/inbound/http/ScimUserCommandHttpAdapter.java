package com.grab.service.account.identity.internal.adapter.inbound.http;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.security.core.scope.RequireScope;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.ProvisionExternalUserHttpMapper;
import com.grab.service.account.identity.internal.adapter.inbound.http.mapper.UpdateExternalUserStatusHttpMapper;
import com.grab.service.account.internal.config.AccountAuthorizationConfig;
import com.grab.service.contract.http.account.identity.UpdateScimStatusHttpRequest;
import com.grab.service.contract.http.account.scim.ScimUser;
import com.identity.application.model.write.ExternalUserProvisionResult;
import com.identity.application.model.write.ProvisionExternalUserCommand;
import com.identity.application.model.write.UpdateExternalUserStatusCommand;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/internal/v1/identity/scim/users")
public class ScimUserCommandHttpAdapter {

    private final CommandBus commandBus;
    private final ProvisionExternalUserHttpMapper provisionMapper;
    private final UpdateExternalUserStatusHttpMapper updateStatusMapper;

    public ScimUserCommandHttpAdapter(
            @Qualifier("accountCommandBus") CommandBus commandBus,
            ProvisionExternalUserHttpMapper provisionMapper,
            UpdateExternalUserStatusHttpMapper updateStatusMapper
    ) {
        this.commandBus = commandBus;
        this.provisionMapper = provisionMapper;
        this.updateStatusMapper = updateStatusMapper;
    }

    @PostMapping
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimUser> provisionUser(@RequestBody ScimUser request) {
        ProvisionExternalUserCommand command = provisionMapper.toCommand(request);
        ExternalUserProvisionResult result = commandBus.dispatch(command);
        ScimUser response = provisionMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }

    @PatchMapping("/by-identifier/{idOrExternalId}/status")
    @RequireScope(allowedScopes = AccountAuthorizationConfig.INTERNAL_SCIM_SCOPE_KEY)
    public ResponseEntity<ScimUser> updateUserStatus(
            @PathVariable String idOrExternalId,
            @RequestBody UpdateScimStatusHttpRequest request
    ) {
        UpdateExternalUserStatusCommand command = updateStatusMapper.toCommand(idOrExternalId, request);
        ExternalUserProvisionResult result = commandBus.dispatch(command);
        ScimUser response = updateStatusMapper.toResponse(result);
        return ResponseEntity.ok(response);
    }
}
