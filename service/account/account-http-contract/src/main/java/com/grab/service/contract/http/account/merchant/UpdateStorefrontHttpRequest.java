package com.grab.service.contract.http.account.merchant;

public record UpdateStorefrontHttpRequest(
        String name,
        String slug,
        String bio,
        String logoStorageKey,
        String bannerStorageKey
) {}
