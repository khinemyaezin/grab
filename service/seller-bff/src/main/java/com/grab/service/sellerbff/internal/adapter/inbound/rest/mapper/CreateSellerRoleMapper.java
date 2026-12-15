package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.command.model.SellerIdentityAdminCommands.CreateRoleCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.CreateRoleRecord;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleOutboundResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class)
public abstract class CreateSellerRoleMapper {

    public CreateRoleCommand toCommand(CreateRoleRequest request) {
        CreateRoleRecord record = toRecord(request);
        return new CreateRoleCommand(record);
    }

    public abstract CreateRoleRecord toRecord(CreateRoleRequest request);

    public abstract RoleResponse toResponse(RoleOutboundResult result);
}
