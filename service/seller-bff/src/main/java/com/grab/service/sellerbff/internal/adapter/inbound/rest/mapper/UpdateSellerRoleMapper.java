package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.request.UpdateRoleRequest;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.command.model.SellerMerchantCommands.UpdateRoleCommand;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RoleOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.UpdateRoleRecord;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class UpdateSellerRoleMapper {

    public UpdateRoleCommand toCommand(String merchantId, String roleCode, UpdateRoleRequest request, String scopeKey, String scopeId) {
        UpdateRoleRecord record = toRecord(request, scopeKey, scopeId);
        return new UpdateRoleCommand(merchantId, roleCode, record);
    }

    public abstract UpdateRoleRecord toRecord(UpdateRoleRequest request, String scopeKey, String scopeId);

    public abstract RoleResponse toResponse(RoleOutboundResult result);
}
