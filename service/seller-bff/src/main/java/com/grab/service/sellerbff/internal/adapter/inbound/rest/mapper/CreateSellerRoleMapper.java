package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.CreateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.CreateRoleCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.CreateRoleRecord;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RoleOutboundResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class CreateSellerRoleMapper {

    public CreateRoleCommand toCommand(String merchantId, CreateRoleRequest request, String scopeKey, String scopeId) {
        CreateRoleRecord record = toRecord(request, scopeKey, scopeId);
        return new CreateRoleCommand(merchantId, record);
    }

    public abstract CreateRoleRecord toRecord(CreateRoleRequest request, String scopeKey, String scopeId);

    public abstract RoleResponse toResponse(RoleOutboundResult result);
}
