package com.grab.service.account.identity.internal.adapter.inbound.http.mapper;

import com.grab.framework.mapper.IdMapper;
import com.grab.service.account.internal.config.CentralMapperConfig;
import com.grab.service.contract.http.account.identity.AssignableAuthorityHttpResponse;
import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.ListAuthoritiesByCodesQuery;
import org.mapstruct.Mapper;

import java.util.Set;

@Mapper(config = CentralMapperConfig.class, uses = IdMapper.class)
public abstract class ListAssignableAuthoritiesHttpMapper {

    public ListAuthoritiesByCodesQuery toQuery(Set<String> authorityCodes) {
        return new ListAuthoritiesByCodesQuery(authorityCodes);
    }

    public abstract AssignableAuthorityHttpResponse toResponse(AssignableAuthorityView result);
}
