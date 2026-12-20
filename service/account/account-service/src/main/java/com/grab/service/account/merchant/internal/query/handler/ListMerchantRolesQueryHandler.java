package com.grab.service.account.merchant.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.merchant.internal.config.MerchantReadTransactional;
import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.write.MerchantRoleResult;
import com.merchant.application.port.inbound.ListMerchantRolesUseCase;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class ListMerchantRolesQueryHandler implements QueryHandler<ListMerchantRolesQuery, Page<MerchantRoleResult>> {

    private final ListMerchantRolesUseCase useCase;

    @Override
    @MerchantReadTransactional
    public Page<MerchantRoleResult> handle(ListMerchantRolesQuery query) {
        return useCase.execute(query);
    }

    @Override
    public Class<ListMerchantRolesQuery> getQueryType() {
        return ListMerchantRolesQuery.class;
    }
}
