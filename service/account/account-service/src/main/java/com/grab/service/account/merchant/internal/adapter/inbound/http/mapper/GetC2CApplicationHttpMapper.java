package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.service.contract.http.account.merchant.C2CApplicationHttpResponse;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import com.merchant.application.model.read.GetC2CApplicationQuery;
import com.merchant.application.model.read.GetC2CApplicationResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetC2CApplicationHttpMapper {

    public abstract GetC2CApplicationQuery toQuery(String applicantUserId);

    public abstract C2CApplicationHttpResponse toResponse(GetC2CApplicationResult result);
}
