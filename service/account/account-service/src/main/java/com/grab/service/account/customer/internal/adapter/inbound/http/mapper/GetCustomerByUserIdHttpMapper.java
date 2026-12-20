package com.grab.service.account.customer.internal.adapter.inbound.http.mapper;

import com.customer.application.model.read.CustomerView;
import com.customer.application.model.read.GetCustomerByUserIdQuery;
import com.grab.service.contract.http.account.customer.CustomerHttpResponse;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCustomerByUserIdHttpMapper {

    public abstract GetCustomerByUserIdQuery toQuery(String userId);

    public abstract CustomerHttpResponse toResponse(CustomerView view);
}
