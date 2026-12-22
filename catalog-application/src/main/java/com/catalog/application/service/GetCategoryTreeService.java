package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.read.CategoryNodeResult;
import com.catalog.application.model.read.CategoryNodeView;
import com.catalog.application.model.read.GetCategoryTreeQuery;
import com.catalog.application.port.inbound.GetCategoryTreeUseCase;
import com.catalog.application.port.outbound.CategoryQueryPort;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;

import java.util.List;

public class GetCategoryTreeService implements GetCategoryTreeUseCase {

    private static final Logger log = Loggers.getLogger(GetCategoryTreeService.class);

    private final CategoryQueryPort categoryQueryRepository;

    public GetCategoryTreeService(CategoryQueryPort categoryQueryRepository) {
        this.categoryQueryRepository = categoryQueryRepository;
    }

    @Override
    public CategoryNodeResult execute(GetCategoryTreeQuery query) {
        String categoryId = query.categoryId();
        log.debug("Handling GetCategoryTreeQuery for categoryId: {}", categoryId);

        return categoryQueryRepository.findTree(categoryId)
                .map(this::mapNode)
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.CategoryNotFound(categoryId)
                ));
    }

    private CategoryNodeResult mapNode(CategoryNodeView node) {
        List<CategoryNodeResult> children = node.children().stream()
                .map(this::mapNode)
                .toList();
        return new CategoryNodeResult(
                node.id(),
                node.name(),
                node.parentId(),
                node.active(),
                node.listingAllowed(),
                node.listingRestriction(),
                children
        );
    }
}
