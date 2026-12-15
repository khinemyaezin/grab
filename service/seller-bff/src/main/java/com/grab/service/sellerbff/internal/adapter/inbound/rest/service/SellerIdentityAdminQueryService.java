package com.grab.service.sellerbff.internal.adapter.inbound.rest.service;

import com.grab.framework.cqrs.query.QueryBus;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.RoleResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.dto.response.SellerAuthorityOptionResponse;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListAssignableAuthoritiesMapper;
import com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper.ListSellerRolesMapper;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListAssignableMerchantAuthoritiesQuery;
import com.grab.service.sellerbff.internal.query.model.SellerIdentityAdminQueries.ListRolesQuery;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.AuthorityOptionOutboundResult;
import com.grab.service.sellerbff.port.outbound.SellerIdentityAdminOutboundPort.RoleOutboundResult;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

@Service
public class SellerIdentityAdminQueryService {

    private final QueryBus queryBus;
    private final ListSellerRolesMapper listRolesMapper;
    private final ListAssignableAuthoritiesMapper listAuthoritiesMapper;

    public SellerIdentityAdminQueryService(
            @Qualifier("sellerQueryBus") QueryBus queryBus,
            ListSellerRolesMapper listRolesMapper,
            ListAssignableAuthoritiesMapper listAuthoritiesMapper
    ) {
        this.queryBus = Objects.requireNonNull(queryBus, "queryBus is required");
        this.listRolesMapper = Objects.requireNonNull(listRolesMapper, "listRolesMapper is required");
        this.listAuthoritiesMapper = Objects.requireNonNull(listAuthoritiesMapper, "listAuthoritiesMapper is required");
    }

    public List<RoleResponse> listRoles(String name, int page, int size) {
        ListRolesQuery query = listRolesMapper.toQuery(name, page, size);
        List<RoleOutboundResult> results = queryBus.dispatch(query);
        if (results == null) {
            return Collections.emptyList();
        }
        return listRolesMapper.toResponse(results);
    }

    public List<SellerAuthorityOptionResponse> listAssignableAuthorities() {
        ListAssignableMerchantAuthoritiesQuery query = listAuthoritiesMapper.toQuery();
        List<AuthorityOptionOutboundResult> results = queryBus.dispatch(query);
        if (results == null) {
            return Collections.emptyList();
        }
        return listAuthoritiesMapper.toResponse(results);
    }
}
