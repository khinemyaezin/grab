package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccountSubjectHttpResponse;
import com.identity.application.model.read.ActiveSubjectView;
import com.identity.application.model.read.ResolveActiveSubjectQuery;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ResolveActiveSubjectHttpMapper {

    public abstract ResolveActiveSubjectQuery toQuery(String userId);

    public abstract AccountSubjectHttpResponse toResponse(ActiveSubjectView result);
}
