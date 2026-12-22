package com.catalog.application.model.write;

import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.id.Id;
import com.grab.framework.cqrs.command.Command;

public record SaveCategoryCommand(
        String name,
        Id parentId,
        Boolean active,
        Boolean listingAllowed,
        ListingRestriction listingRestriction
) implements Command<SaveCategoryResult> {
}
