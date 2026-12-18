package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerMerchantQueries.ListRolesQuery;
import com.grab.service.sellerbff.port.outbound.SellerMerchantOutboundPort.RoleOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListSellerRolesMapper {

    public abstract ListRolesQuery toQuery(String merchantId, String name, int page, int size, String scopeKey, String scopeId);

    public abstract List<RoleResponse> toResponse(List<RoleOutboundResult> results);

    public abstract RoleResponse toResponse(RoleOutboundResult result);
}
