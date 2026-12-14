package com.merchant.application.port.inbound;

import com.merchant.application.model.read.GetBusinessMerchantApplicationQuery;
import com.merchant.application.model.read.GetBusinessMerchantApplicationResult;

public interface GetBusinessMerchantApplicationUseCase {
    GetBusinessMerchantApplicationResult execute(GetBusinessMerchantApplicationQuery query);
}
