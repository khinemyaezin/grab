package com.grab.service.contract.http.channel.discovery;

public record StorefrontSearchHttpRequest(
        String publishableKey,
        String countryCode,
        String locale,
        String keyword,
        String categoryId,
        String condition,
        int page,
        int size
) {
}
