package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AccountSubjectHttpResponse;
import com.grab.service.contract.http.account.identity.VerifyAccountCredentialsHttpRequest;
import com.identity.application.model.read.VerifiedSeller;
import com.identity.application.model.read.VerifySellerCredentialsQuery;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class VerifyAccountCredentialsHttpMapper {

    public abstract VerifySellerCredentialsQuery toQuery(VerifyAccountCredentialsHttpRequest request);

    public abstract AccountSubjectHttpResponse toResponse(VerifiedSeller result);
}
