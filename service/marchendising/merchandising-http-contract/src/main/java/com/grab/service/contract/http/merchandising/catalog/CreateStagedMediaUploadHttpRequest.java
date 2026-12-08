package com.grab.service.contract.http.merchandising.catalog;

public record CreateStagedMediaUploadHttpRequest(
        String merchantId,
        String filename,
        String contentType,
        Long sizeBytes
) {}
