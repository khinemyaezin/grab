package com.grab.service.account.identity.internal.query.handler;

import com.grab.framework.cqrs.query.QueryHandler;
import com.grab.service.account.identity.internal.config.IdentityReadTransactional;
import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.ListAuthoritiesByCodesQuery;
import com.identity.application.port.inbound.ListAuthoritiesByCodesUseCase;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ListAuthoritiesByCodesQueryHandler
        implements QueryHandler<ListAuthoritiesByCodesQuery, List<AssignableAuthorityView>> {

    private final ListAuthoritiesByCodesUseCase listAuthoritiesByCodesUseCase;

    public ListAuthoritiesByCodesQueryHandler(ListAuthoritiesByCodesUseCase listAuthoritiesByCodesUseCase) {
        this.listAuthoritiesByCodesUseCase = listAuthoritiesByCodesUseCase;
    }

    @Override
    @IdentityReadTransactional
    public List<AssignableAuthorityView> handle(ListAuthoritiesByCodesQuery query) {
        return listAuthoritiesByCodesUseCase.execute(query);
    }

    @Override
    public Class<ListAuthoritiesByCodesQuery> getQueryType() {
        return ListAuthoritiesByCodesQuery.class;
    }
}
