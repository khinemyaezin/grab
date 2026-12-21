package com.grab.service.contract.http.merchandising.catalog;

public record UpdateProductHttpRequest(
        String name,
        String categoryId,
        String condition,
        String slug,
        Long expectedProductVersion
) {
}
