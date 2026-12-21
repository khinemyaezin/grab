package com.grab.service.sellerbff.internal.adapter.inbound.rest.mapper;

import org.mapstruct.Named;
import org.springframework.stereotype.Component;

@Component
public class StorefrontPublicPathMapper {

    @Named("toPublicPath")
    public String toPublicPath(String slug) {
        if (slug == null || slug.isBlank()) {
            return null;
        }
        return "/s/" + slug;
    }
}
