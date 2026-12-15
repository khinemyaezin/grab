package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.config.CentralMapperConfig;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListRolesQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleOutboundResult;
import org.mapstruct.Mapper;

import java.util.List;

@Mapper(config = CentralMapperConfig.class)
public abstract class ListSellerRolesMapper {

    public abstract ListRolesQuery toQuery(String name, int page, int size);

    public abstract List<RoleResponse> toResponse(List<RoleOutboundResult> results);

    public abstract RoleResponse toResponse(RoleOutboundResult result);
}
