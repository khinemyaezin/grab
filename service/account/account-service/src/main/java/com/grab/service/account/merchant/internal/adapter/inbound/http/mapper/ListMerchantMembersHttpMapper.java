package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.read.ListMerchantMembersQuery;
import com.merchant.application.model.write.MerchantMemberResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListMerchantMembersHttpMapper {

    public abstract ListMerchantMembersQuery toQuery(String merchantId);

    public abstract MemberHttpResponse toResponse(MerchantMemberResult result);
}
