package com.grab.service.contract.http.account.merchant;

public record CreateStorefrontHttpRequest(
        String merchantId,
        String name,
        String slug
) {}
