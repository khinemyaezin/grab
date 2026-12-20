package com.merchant.domain.policy.impl;

import com.merchant.domain.aggregate.MerchantAccount;
import com.merchant.domain.enums.MerchantType;
import com.merchant.domain.policy.MerchantApprovalPolicy;

public final class SystemDefaultMerchantApprovalPolicy implements MerchantApprovalPolicy {

    public SystemDefaultMerchantApprovalPolicy() {
    }

    @Override
    public boolean canAutoApprove(MerchantAccount merchant) {
        if (merchant == null) {
            return false;
        }
        MerchantType type = merchant.getType();
        if (type == null) {
            return false;
        }
        return type.supportsSellerOnboarding();
    }
}
