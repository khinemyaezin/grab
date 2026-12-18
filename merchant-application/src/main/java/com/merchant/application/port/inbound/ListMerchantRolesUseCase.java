package com.merchant.application.port.inbound;

import com.merchant.application.model.read.ListMerchantRolesQuery;
import com.merchant.application.model.write.MerchantRoleResult;
import org.springframework.data.domain.Page;

public interface ListMerchantRolesUseCase {
    Page<MerchantRoleResult> execute(ListMerchantRolesQuery query);
}

