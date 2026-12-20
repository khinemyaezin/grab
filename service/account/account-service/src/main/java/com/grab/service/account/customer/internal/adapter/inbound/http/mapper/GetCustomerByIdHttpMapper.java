package com.grab.service.account.customer.internal.adapter.inbound.http.mapper;

import com.customer.application.model.read.CustomerView;
import com.customer.application.model.read.GetCustomerByIdQuery;
import com.grab.service.contract.http.account.customer.CustomerHttpResponse;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.framework.mapper.IdMapper;
import org.mapstruct.Mapper;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class GetCustomerByIdHttpMapper {

    public abstract GetCustomerByIdQuery toQuery(String customerId);

    public abstract CustomerHttpResponse toResponse(CustomerView view);
}
