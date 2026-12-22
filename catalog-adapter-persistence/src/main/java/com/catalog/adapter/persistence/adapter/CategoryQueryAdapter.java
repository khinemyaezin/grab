package com.catalog.adapter.persistence.adapter;

import com.catalog.adapter.persistence.entity.CategoryEntity;
import com.catalog.adapter.persistence.repository.CategoryJpaRepo;
import com.catalog.application.port.outbound.CategoryQueryPort;
import com.catalog.application.model.read.CategoryNodeView;
import com.catalog.adapter.persistence.repository.CategoryNodeRepository;
import com.catalog.application.model.read.CategoryChildrenView;
import com.catalog.application.model.read.CategoryView;
import com.catalog.domain.valueobject.ListingRestriction;
import com.grab.framework.logger.Logger;
import com.grab.framework.logger.Loggers;
import com.grab.framework.support.PersistenceExecutor;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

@RequiredArgsConstructor
public class CategoryQueryAdapter implements CategoryQueryPort {

    private static final Logger log = Loggers.getLogger(CategoryQueryAdapter.class);

    private final CategoryJpaRepo categoryJpaRepo;
    private final CategoryNodeRepository categoryNodeRepository;
    private final PersistenceExecutor executor;

    @Override
    public boolean exists(String categoryId) {
        log.debug("Checking category existence for id={}", categoryId);
        return executor.query("Category", () -> categoryJpaRepo.findByUuid(categoryId).isPresent());
    }

    @Override
    public Optional<CategoryNodeView> findTree(String categoryId) {
        log.debug("Loading category tree for id={}", categoryId);
        return executor.query("Category", () -> categoryNodeRepository.findSubtree(categoryId));
    }

    @Override
    public Optional<CategoryChildrenView> findChildren(String categoryId) {
        log.debug("Loading category children for id={}", categoryId);
        return executor.query("Category", () -> categoryJpaRepo.findByUuid(categoryId)
                .map(category -> new CategoryChildrenView(
                        category.getUuid(),
                        categoryNodeRepository.findImmediateChildren(categoryId).stream()
                                .map(child -> toCategoryView(child, category.getUuid()))
                                .toList()
                )));
    }

    @Override
    public Optional<CategoryView> findParent(String categoryId) {
        log.debug("Loading category parent for id={}", categoryId);
        return executor.query("Category", () -> categoryNodeRepository.findParent(categoryId)
                .map(parent -> toCategoryView(
                        parent,
                        categoryNodeRepository.findParent(parent)
                                .map(CategoryEntity::getUuid)
                                .orElse(null)
                )));
    }

    @Override
    public List<CategoryView> findLeafNodesByName(String name, ListingRestriction listingRestriction) {
        log.debug("Searching leaf nodes by name={} listingRestriction={}", name, listingRestriction);
        String trimmedName = name == null ? null : name.trim();
        String namePattern = (trimmedName == null || trimmedName.isEmpty())
                ? null
                : "%" + trimmedName.toLowerCase(Locale.ROOT) + "%";
        return executor.query("Category", () -> categoryJpaRepo.findLeafViews(namePattern, listingRestriction));
    }

    @Override
    public List<CategoryView> findViewByIds(List<String> ids) {
        log.debug("Searching nodes by ids={}", ids);
        return executor.query("Category", ()->
            categoryJpaRepo.findAllByUuids(ids));
    }

    @Override
    public List<CategoryNodeView> findRootTrees() {
        log.debug("Loading root category trees");
        return executor.query("Category", () ->
                categoryJpaRepo.findByDepthOrderByLftAsc(0).stream()
                        .map(root -> categoryNodeRepository.findSubtree(root.getUuid()))
                        .flatMap(Optional::stream)
                        .toList());
    }

    private CategoryView toCategoryView(CategoryEntity entity, String parentId) {
        boolean leaf = entity.getLft() == null || entity.getRgt() == null
                || (entity.getRgt() - entity.getLft() == 1);
        return new CategoryView(
                entity.getUuid(),
                entity.getName(),
                parentId,
                Boolean.TRUE.equals(entity.getActive()),
                Boolean.TRUE.equals(entity.getListingAllowed()),
                ListingRestriction.defaultIfNull(entity.getListingRestriction()),
                leaf
        );
    }
}
