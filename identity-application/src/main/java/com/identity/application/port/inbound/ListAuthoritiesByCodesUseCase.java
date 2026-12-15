package com.identity.application.port.inbound;

import com.identity.application.model.read.AssignableAuthorityView;
import com.identity.application.model.read.ListAuthoritiesByCodesQuery;

import java.util.List;

public interface ListAuthoritiesByCodesUseCase {
    List<AssignableAuthorityView> execute(ListAuthoritiesByCodesQuery query);
}
