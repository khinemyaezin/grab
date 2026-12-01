package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.service.contract.http.account.merchant.FirstPartyApplicationHttpResponse;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import com.merchant.application.model.read.GetFirstPartyRetailerApplicationQuery;
import com.merchant.application.model.read.GetFirstPartyRetailerApplicationResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetFirstPartyRetailerApplicationHttpMapper {

    public abstract GetFirstPartyRetailerApplicationQuery toQuery(String applicantUserId);

    public abstract FirstPartyApplicationHttpResponse toResponse(GetFirstPartyRetailerApplicationResult result);
}
