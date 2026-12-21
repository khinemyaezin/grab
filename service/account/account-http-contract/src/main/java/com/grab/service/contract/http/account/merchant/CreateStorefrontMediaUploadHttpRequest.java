package com.grab.service.contract.http.account.merchant;

public record CreateStorefrontMediaUploadHttpRequest(
        String mediaType,
        String filename,
        String contentType,
        Long sizeBytes
) {}
