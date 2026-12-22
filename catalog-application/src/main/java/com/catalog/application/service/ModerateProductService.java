package com.catalog.application.service;

import com.catalog.application.exception.CatalogServiceError;
import com.catalog.application.exception.CatalogServiceException;
import com.catalog.application.model.write.ModerateProductCommand;
import com.catalog.application.model.write.ModerateProductResult;
import com.catalog.application.port.inbound.ModerateProductUseCase;
import com.catalog.domain.aggregate.Category;
import com.catalog.domain.aggregate.Product;
import com.catalog.domain.port.outbound.CategoryRepository;
import com.catalog.domain.port.outbound.ProductRepository;
import com.catalog.domain.valueobject.ProductStatus;

import java.util.Locale;
import java.util.Objects;

public class ModerateProductService implements ModerateProductUseCase {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final CategoryEligibilityValidator categoryEligibilityValidator;

    public ModerateProductService(
            ProductRepository productRepository,
            CategoryRepository categoryRepository,
            CategoryEligibilityValidator categoryEligibilityValidator
    ) {
        this.productRepository = Objects.requireNonNull(productRepository, "productRepository");
        this.categoryRepository = Objects.requireNonNull(categoryRepository, "categoryRepository");
        this.categoryEligibilityValidator = Objects.requireNonNull(categoryEligibilityValidator, "categoryEligibilityValidator");
    }

    @Override
    public ModerateProductResult execute(ModerateProductCommand command) {
        Product product = productRepository.find(command.productId(), command.merchantId())
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.ProductNotFound(command.productId().getValue())
                ));

        Category category = categoryRepository.find(product.getCategoryId())
                .orElseThrow(() -> new CatalogServiceException(
                        new CatalogServiceError.CategoryNotFound(product.getCategoryId().getValue())
                ));

        String oldStatus = product.getStatus().name();
        Action action = Action.valueOf(command.action().trim().toUpperCase(Locale.ROOT));

        switch (action) {
            case PUBLISH -> {
                categoryEligibilityValidator.validate(category, command.merchantId());
                product.publish();
            }
            case SUSPEND -> product.suspend(command.reason());
            case RESTORE -> {
                ProductStatus restoreTarget = resolveRestoreTarget(command.targetStatus());
                if (restoreTarget == ProductStatus.ACTIVE) {
                    categoryEligibilityValidator.validate(category, command.merchantId());
                }
                product.restore(restoreTarget);
            }
        }

        productRepository.save(product);
        return new ModerateProductResult(
                product.getId().getValue(),
                action.name(),
                oldStatus,
                product.getStatus().name(),
                command.reason()
        );
    }

    private ProductStatus resolveRestoreTarget(String rawTargetStatus) {
        if (rawTargetStatus == null || rawTargetStatus.isBlank()) {
            return ProductStatus.DRAFT;
        }
        String normalized = rawTargetStatus.trim().toUpperCase(Locale.ROOT);
        try {
            return ProductStatus.valueOf(normalized);
        } catch (IllegalArgumentException ex) {
            throw new CatalogServiceException(
                    new CatalogServiceError.InvalidEnumValue("ProductStatus", rawTargetStatus)
            );
        }
    }

    private enum Action {
        PUBLISH,
        SUSPEND,
        RESTORE
    }
}
