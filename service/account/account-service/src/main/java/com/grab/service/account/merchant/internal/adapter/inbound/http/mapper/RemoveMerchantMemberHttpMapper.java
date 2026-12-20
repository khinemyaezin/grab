package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.MemberHttpResponse;
import com.merchant.application.model.write.MerchantMemberResult;
import com.merchant.application.model.write.RemoveMerchantMemberCommand;
import org.mapstruct.Mapper;

import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class RemoveMerchantMemberHttpMapper {

    public abstract RemoveMerchantMemberCommand toCommand(
            String merchantId,
            String memberId,
            String actorId,
            Set<String> actorRoleCodes
    );

    public abstract MemberHttpResponse toResponse(MerchantMemberResult result);
}
