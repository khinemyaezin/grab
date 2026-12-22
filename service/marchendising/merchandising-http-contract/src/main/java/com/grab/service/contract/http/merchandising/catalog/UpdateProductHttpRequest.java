package com.grab.service.contract.http.merchandising.catalog;

public record UpdateProductHttpRequest(
        String name,
        String categoryId,
        String condition,
        String conditionNote,
        String slug,
        Long expectedProductVersion
) {
}
