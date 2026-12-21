package com.merchant.application.model.read;

import com.grab.framework.cqrs.query.Query;

import java.util.Optional;

public record ResolveStorefrontBySlugQuery(String slug) implements Query<Optional<PublicStorefrontView>> {
}
