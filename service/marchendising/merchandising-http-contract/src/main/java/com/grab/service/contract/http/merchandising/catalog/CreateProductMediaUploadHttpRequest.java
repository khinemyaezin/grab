package com.grab.service.contract.http.merchandising.catalog;

public record CreateProductMediaUploadHttpRequest(
        String merchantId,
        String productId,
        String filename,
        String contentType,
        Long sizeBytes
) {}
