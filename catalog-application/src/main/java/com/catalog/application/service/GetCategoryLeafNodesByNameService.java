package com.catalog.application.service;

import com.catalog.application.model.read.CategoryLeavesResult;
import com.catalog.application.model.read.CategoryResult;
import com.catalog.application.model.read.CategoryView;
import com.catalog.application.model.read.GetCategoryLeafNodesByNameQuery;
import com.catalog.application.port.inbound.GetCategoryLeafNodesByNameUseCase;
import com.catalog.application.port.outbound.CategoryQueryPort;
import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;

import java.util.List;

public class GetCategoryLeafNodesByNameService implements GetCategoryLeafNodesByNameUseCase {

    private static final Logger log = Loggers.getLogger(GetCategoryLeafNodesByNameService.class);

    private final CategoryQueryPort categoryQueryRepository;

    public GetCategoryLeafNodesByNameService(CategoryQueryPort categoryQueryRepository) {
        this.categoryQueryRepository = categoryQueryRepository;
    }

    @Override
    public CategoryLeavesResult execute(GetCategoryLeafNodesByNameQuery query) {
        String name = query.name();
        ListingRestriction listingRestriction = query.listingRestriction();
        log.debug("Handling GetCategoryLeafNodesByNameQuery for name={} listingRestriction={}", name, listingRestriction);

        List<CategoryView> leaves = categoryQueryRepository.findLeafNodesByName(name, listingRestriction);
        List<CategoryResult> results = leaves.stream()
                .map(this::mapToResult)
                .toList();
        return new CategoryLeavesResult(results);
    }

    private CategoryResult mapToResult(CategoryView category) {
        return new CategoryResult(
                category.id(),
                category.name(),
                category.parentId(),
                category.active(),
                category.listingAllowed(),
                category.listingRestriction()
        );
    }
}
