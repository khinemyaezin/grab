package com.grab.service.account.merchant.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.merchant.MerchantInvitationHttpResponse;
import com.merchant.application.model.read.ListMyPendingInvitationsQuery;
import com.merchant.application.model.write.MerchantInvitationResult;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListMyPendingInvitationsHttpMapper {

    public abstract ListMyPendingInvitationsQuery toQuery(String userId, String userEmail);

    public abstract MerchantInvitationHttpResponse toResponse(MerchantInvitationResult result);
}
