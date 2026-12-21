package com.merchant.application.service;

import com.merchant.application.model.read.PublicStorefrontView;
import com.merchant.application.model.read.ResolveStorefrontBySlugQuery;
import com.merchant.application.port.inbound.ResolveStorefrontBySlugUseCase;
import com.merchant.application.port.outbound.StorefrontQueryPort;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.Locale;
import java.util.Optional;

@RequiredArgsConstructor
public class ResolveStorefrontBySlugService implements ResolveStorefrontBySlugUseCase {

    private final StorefrontQueryPort storefrontQueryPort;

    @Override
    public Optional<PublicStorefrontView> execute(ResolveStorefrontBySlugQuery query) {
        if (query.slug() == null || query.slug().isBlank()) {
            return Optional.empty();
        }
        return storefrontQueryPort.findPublicBySlug(
                query.slug().trim().toLowerCase(Locale.ROOT),
                Instant.now()
        );
    }
}
