package com.merchant.application.port.inbound;

import com.merchant.application.model.read.PublicStorefrontView;
import com.merchant.application.model.read.ResolveStorefrontBySlugQuery;

import java.util.Optional;

public interface ResolveStorefrontBySlugUseCase {
    Optional<PublicStorefrontView> execute(ResolveStorefrontBySlugQuery query);
}
