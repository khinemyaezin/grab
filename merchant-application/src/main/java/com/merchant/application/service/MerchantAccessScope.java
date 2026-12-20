package com.merchant.application.service;

import com.merchant.domain.exception.MerchantDomainError;
import com.merchant.domain.exception.MerchantDomainException;

record MerchantAccessScope(String scopeKey, String scopeId) {

    static MerchantAccessScope require(String scopeKey, String scopeId) {
        if (scopeKey == null || scopeKey.isBlank()) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("scopeKey"),
                    "Access scope key is required"
            );
        }
        if (scopeId == null || scopeId.isBlank()) {
            throw new MerchantDomainException(
                    new MerchantDomainError.InvalidField("scopeId"),
                    "Access scope ID is required"
            );
        }
        return new MerchantAccessScope(scopeKey.trim(), scopeId.trim());
    }
}
