package com.merchant.application.port.inbound;

import com.merchant.application.model.read.AssignableMerchantAuthorityResult;
import com.merchant.application.model.read.ListAssignableMerchantAuthoritiesQuery;

import java.util.List;

public interface ListAssignableMerchantAuthoritiesUseCase {
    List<AssignableMerchantAuthorityResult> execute(ListAssignableMerchantAuthoritiesQuery query);
}

