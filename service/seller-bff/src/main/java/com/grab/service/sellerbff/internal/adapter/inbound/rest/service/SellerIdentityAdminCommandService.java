package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.command.CommandBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.CreateSellerRoleMapper;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.CreateRoleCommand;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.GrantAuthorityCommand;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.RevokeAuthorityCommand;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Objects;

@Service
public class SellerIdentityAdminCommandService {

    private final CommandBus commandBus;
    private final CreateSellerRoleMapper createRoleMapper;

    public SellerIdentityAdminCommandService(
            @Qualifier("sellerCommandBus") CommandBus commandBus,
            CreateSellerRoleMapper createRoleMapper
    ) {
        this.commandBus = Objects.requireNonNull(commandBus, "commandBus is required");
        this.createRoleMapper = Objects.requireNonNull(createRoleMapper, "createRoleMapper is required");
    }

    public RoleResponse createRole(CreateRoleRequest request) {
        CreateRoleCommand command = createRoleMapper.toCommand(request);
        RoleOutboundResult result = commandBus.dispatch(command);
        return createRoleMapper.toResponse(result);
    }

    public void grantAuthority(String roleCode, String authorityCode) {
        GrantAuthorityCommand command = new GrantAuthorityCommand(roleCode, authorityCode);
        commandBus.dispatch(command);
    }

    public void revokeAuthority(String roleCode, String authorityCode) {
        RevokeAuthorityCommand command = new RevokeAuthorityCommand(roleCode, authorityCode);
        commandBus.dispatch(command);
    }
}
