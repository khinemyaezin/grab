package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.RoleItemHttpResponse;
import com.identity.application.model.read.ListRolesQuery;
import com.identity.application.model.read.ListRolesResult;
import com.identity.application.model.read.RoleSearchCriteria;
import org.mapstruct.Mapper;
import org.springframework.data.domain.PageRequest;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListRolesHttpMapper {

    public ListRolesQuery toQuery(RoleSearchCriteria criteria, int page, int size) {
        return new ListRolesQuery(criteria, PageRequest.of(page, size));
    }

    public abstract RoleItemHttpResponse toResponse(ListRolesResult result);
}
