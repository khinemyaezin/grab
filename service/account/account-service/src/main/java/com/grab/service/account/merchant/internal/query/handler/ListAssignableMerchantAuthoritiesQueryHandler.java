package com.grab.service.account.merchant.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.merchant.internal.config.MerchantReadTransactional;
import com.merchant.application.model.read.AssignableMerchantAuthorityResult;
import com.merchant.application.model.read.ListAssignableMerchantAuthoritiesQuery;
import com.merchant.application.port.inbound.ListAssignableMerchantAuthoritiesUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ListAssignableMerchantAuthoritiesQueryHandler
        implements QueryHandler<ListAssignableMerchantAuthoritiesQuery, List<AssignableMerchantAuthorityResult>> {

    private final ListAssignableMerchantAuthoritiesUseCase useCase;

    @Override
    @MerchantReadTransactional
    public List<AssignableMerchantAuthorityResult> handle(ListAssignableMerchantAuthoritiesQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<ListAssignableMerchantAuthoritiesQuery> getQueryType() {
        return ListAssignableMerchantAuthoritiesQuery.class;
    }
}
